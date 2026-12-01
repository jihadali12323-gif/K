package com.example.camera

import android.content.Context
import android.view.Choreographer
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.ZoomState
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

data class ZoomControllerState(
    val zoomRatio: Float = 1f,
    val linearZoom: Float = 0f,
    val minZoomRatio: Float = 0.5f,
    val maxZoomRatio: Float = 10f,
    val hardwareMinZoomRatio: Float = 1f,
    val hardwareMaxZoomRatio: Float = 10f,
    val targetHardwareZoomRatio: Float = 1f,
    val confirmedHardwareZoomRatio: Float = 1f,
    val zoomVelocity: Float = 0f,
    val isAnimating: Boolean = false,
    val isInteracting: Boolean = false,
)

internal fun mapUiZoomToHardwareZoom(
    uiZoom: Float,
    hwMin: Float,
    hwMax: Float,
    isSeparateUltraWideLens: Boolean,
    hasTrueUltraWideCapability: Boolean,
): Float {
    val safeHwMin = hwMin.coerceAtLeast(0.4f)
    val safeHwMax = hwMax.coerceAtLeast(safeHwMin)
    if (isSeparateUltraWideLens) {
        // Bound directly to the physical ultra-wide lens where 1.0f hardware == 0.5x UI.
        return ((uiZoom / 0.5f) * safeHwMin).coerceIn(safeHwMin, safeHwMax)
    }
    if (safeHwMin <= 0.72f) {
        // Multi-camera logical device natively supports ultra-wide (< 1.0x).
        return if (uiZoom < 1f && safeHwMin > 0.5f) {
            val t = ((uiZoom - 0.5f) / 0.5f).coerceIn(0f, 1f)
            (safeHwMin + (1f - safeHwMin) * t).coerceIn(safeHwMin, safeHwMax)
        } else {
            uiZoom.coerceIn(safeHwMin, safeHwMax)
        }
    }
    if (!hasTrueUltraWideCapability && safeHwMin >= 0.95f && safeHwMax >= 1.5f) {
        // Single-lens fallback: give real widening headroom between 0.5x (hwMin) and 1.0x (1.16 * hwMin).
        val wideRef = (safeHwMin * 1.16f).coerceAtMost(safeHwMax)
        return when {
            uiZoom <= 1f -> {
                val t = ((uiZoom - 0.5f) / 0.5f).coerceIn(0f, 1f)
                (safeHwMin + (wideRef - safeHwMin) * t).coerceIn(safeHwMin, safeHwMax)
            }
            uiZoom <= 2f -> {
                val t = (uiZoom - 1f).coerceIn(0f, 1f)
                (wideRef + (2f.coerceAtMost(safeHwMax) - wideRef) * t).coerceIn(safeHwMin, safeHwMax)
            }
            else -> uiZoom.coerceIn(safeHwMin, safeHwMax)
        }
    }
    return uiZoom.coerceIn(safeHwMin, safeHwMax)
}

/**
 * State-based VSync-paced zoom controller (60-120 FPS via [Choreographer]) backed by
 * CameraX [ZoomState]. Coalesces in-flight CameraControl futures with a 28ms stall-guard
 * so rapid drags, pinches, flings, and preset transitions remain buttery-smooth.
 */
class ZoomController(context: Context) {

    private val mainExecutor = ContextCompat.getMainExecutor(context)

    private val _state = MutableStateFlow(ZoomControllerState())
    val state: StateFlow<ZoomControllerState> = _state.asStateFlow()

    private var activeCamera: Camera? = null
    private var observedCameraInfo: CameraInfo? = null
    private var zoomObserver: Observer<ZoomState>? = null

    private var isSeparateUltraWideLens = false
    private var hasTrueUltraWideCapability = false

    private var inFlightZoomFuture = false
    private var pendingHardwareZoom: Float? = null
    private var lastHwDispatchNs = 0L

    private var animationJob: Job? = null
    private var velocityDecayJob: Job? = null
    private var lastDragSampleNs = 0L

    fun attachCamera(
        camera: Camera,
        lifecycleOwner: LifecycleOwner,
        uiMinZoom: Float,
        uiMaxZoom: Float,
        isSeparateUltraWideLens: Boolean,
        hasTrueUltraWideCapability: Boolean,
        targetUiZoomAfterBind: Float? = null,
    ) {
        detachObserver()
        activeCamera = camera
        inFlightZoomFuture = false
        pendingHardwareZoom = null
        lastHwDispatchNs = 0L
        this.isSeparateUltraWideLens = isSeparateUltraWideLens
        this.hasTrueUltraWideCapability = hasTrueUltraWideCapability

        val info = camera.cameraInfo
        val initial = info.zoomState.value
        val hwMin = (initial?.minZoomRatio ?: 1f).coerceAtLeast(0.4f)
        val hwMax = (initial?.maxZoomRatio ?: 10f).coerceAtLeast(hwMin)
        val effMin = uiMinZoom.coerceAtLeast(0.5f)
        val effMax = uiMaxZoom.coerceAtLeast(effMin + 0.5f)
        val preservedOrTarget = (targetUiZoomAfterBind ?: _state.value.zoomRatio).coerceIn(effMin, effMax)
        val targetHw =
            mapUiZoomToHardwareZoom(
                uiZoom = preservedOrTarget,
                hwMin = hwMin,
                hwMax = hwMax,
                isSeparateUltraWideLens = isSeparateUltraWideLens,
                hasTrueUltraWideCapability = hasTrueUltraWideCapability,
            )

        _state.update {
            it.copy(
                zoomRatio = preservedOrTarget,
                linearZoom = ratioToLinearApprox(preservedOrTarget, effMin, effMax),
                minZoomRatio = effMin,
                maxZoomRatio = effMax,
                hardwareMinZoomRatio = hwMin,
                hardwareMaxZoomRatio = hwMax,
                targetHardwareZoomRatio = targetHw,
                confirmedHardwareZoomRatio = (initial?.zoomRatio ?: hwMin).coerceIn(hwMin, hwMax),
            )
        }
        if (abs(preservedOrTarget - 1f) > 0.01f || targetUiZoomAfterBind != null) {
            dispatchUiZoomToCamera(preservedOrTarget)
        }

        val observer =
            Observer<ZoomState> { zs ->
                val curHwMin = zs.minZoomRatio.coerceAtLeast(0.4f)
                val curHwMax = zs.maxZoomRatio.coerceAtLeast(curHwMin)
                val confirmedHw = zs.zoomRatio.coerceIn(curHwMin, curHwMax)
                _state.update { current ->
                    current.copy(
                        hardwareMinZoomRatio = curHwMin,
                        hardwareMaxZoomRatio = curHwMax,
                        confirmedHardwareZoomRatio = confirmedHw,
                    )
                }
            }
        observedCameraInfo = info
        zoomObserver = observer
        info.zoomState.observe(lifecycleOwner, observer)
    }

    fun detach() {
        animationJob?.cancel()
        animationJob = null
        velocityDecayJob?.cancel()
        velocityDecayJob = null
        detachObserver()
        activeCamera = null
        inFlightZoomFuture = false
        pendingHardwareZoom = null
    }

    private fun detachObserver() {
        val info = observedCameraInfo
        val obs = zoomObserver
        if (info != null && obs != null) {
            info.zoomState.removeObserver(obs)
        }
        observedCameraInfo = null
        zoomObserver = null
    }

    fun resetToDefault() {
        animationJob?.cancel()
        animationJob = null
        velocityDecayJob?.cancel()
        velocityDecayJob = null
        val minZ = _state.value.minZoomRatio
        val maxZ = _state.value.maxZoomRatio
        val defaultZoom = 1f.coerceIn(minZ, maxZ)
        _state.update {
            it.copy(
                zoomRatio = defaultZoom,
                linearZoom = ratioToLinearApprox(defaultZoom, minZ, maxZ),
                zoomVelocity = 0f,
                isAnimating = false,
                isInteracting = false,
            )
        }
    }

    fun beginInteraction() {
        animationJob?.cancel()
        animationJob = null
        velocityDecayJob?.cancel()
        velocityDecayJob = null
        lastDragSampleNs = System.nanoTime()
        _state.update { it.copy(isAnimating = false, isInteracting = true) }
    }

    fun endInteraction(scope: CoroutineScope? = null) {
        _state.update { it.copy(isInteracting = false) }
        if (scope != null && abs(_state.value.zoomVelocity) > 0.05f) {
            scheduleVelocityFeather(scope)
        } else {
            _state.update { it.copy(zoomVelocity = 0f) }
        }
    }

    /**
     * Applies an immediate zoom ratio change (used by sliders and pinch-to-zoom).
     * Cancels preset animations and dispatches directly with future coalescing for zero finger lag.
     */
    fun setZoomRatioImmediate(
        ratio: Float,
        velocityOctPerSec: Float? = null,
    ) {
        animationJob?.cancel()
        animationJob = null
        val snap = _state.value
        val minZ = snap.minZoomRatio.coerceAtLeast(0.5f)
        val maxZ = snap.maxZoomRatio.coerceAtLeast(minZ)
        val clamped = ratio.coerceIn(minZ, maxZ)

        val resolvedVelocity =
            if (velocityOctPerSec != null) {
                velocityOctPerSec
            } else {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastDragSampleNs) / 1_000_000_000f).coerceIn(0.004f, 0.06f)
                lastDragSampleNs = nowNs
                val dOct = ln(clamped / snap.zoomRatio.coerceAtLeast(0.1f)) / ln(2f)
                val inst = (dOct / dt).coerceIn(-7.5f, 7.5f)
                snap.zoomVelocity * 0.45f + inst * 0.55f
            }.coerceIn(-7.5f, 7.5f)

        val targetHw =
            mapUiZoomToHardwareZoom(
                uiZoom = clamped,
                hwMin = snap.hardwareMinZoomRatio,
                hwMax = snap.hardwareMaxZoomRatio,
                isSeparateUltraWideLens = isSeparateUltraWideLens,
                hasTrueUltraWideCapability = hasTrueUltraWideCapability,
            )

        _state.update {
            it.copy(
                zoomRatio = clamped,
                linearZoom = ratioToLinearApprox(clamped, minZ, maxZ),
                targetHardwareZoomRatio = targetHw,
                zoomVelocity = resolvedVelocity,
                isAnimating = false,
            )
        }
        dispatchHardwareZoomToCamera(targetHw)
    }

    /**
     * Applies an incremental horizontal drag delta in perceptual logarithmic octave space
     * relative to the authoritative current zoom state so sliding tracks the finger 1:1.
     */
    fun dragByOctaveDelta(dragPx: Float, pixelsPerOctave: Float = 165f): Float {
        val snap = _state.value
        val minZ = snap.minZoomRatio.coerceAtLeast(0.5f)
        val maxZ = snap.maxZoomRatio.coerceAtLeast(minZ + 0.1f)
        val curOct = ln(snap.zoomRatio.coerceAtLeast(0.1f)) / ln(2f)
        val minOct = ln(minZ) / ln(2f)
        val maxOct = ln(maxZ) / ln(2f)
        val octaveDelta = -dragPx / pixelsPerOctave.coerceAtLeast(24f)
        val nextOct = (curOct + octaveDelta).coerceIn(minOct, maxOct)
        val nextZoom = exp(nextOct * ln(2f)).coerceIn(minZ, maxZ)

        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastDragSampleNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
        lastDragSampleNs = nowNs
        val instantVelocity = (octaveDelta / dt).coerceIn(-7.5f, 7.5f)
        val smoothedVelocity = snap.zoomVelocity * 0.4f + instantVelocity * 0.6f

        if (abs(nextZoom - snap.zoomRatio) >= 0.0002f) {
            setZoomRatioImmediate(nextZoom, smoothedVelocity)
        } else {
            _state.update { it.copy(zoomVelocity = smoothedVelocity) }
        }
        return nextOct
    }

    /**
     * VSync-locked exponential-decay fling in logarithmic octave space when flicking the zoom wheel.
     */
    fun flingByOctaveVelocity(
        scope: CoroutineScope,
        velocityPxPerSec: Float,
        pixelsPerOctave: Float = 165f,
    ) {
        if (abs(velocityPxPerSec) < 95f) {
            scheduleVelocityFeather(scope)
            return
        }
        val snap = _state.value
        val minZ = snap.minZoomRatio.coerceAtLeast(0.5f)
        val maxZ = snap.maxZoomRatio.coerceAtLeast(minZ + 0.1f)
        val minOct = ln(minZ) / ln(2f)
        val maxOct = ln(maxZ) / ln(2f)
        var currentOct = (ln(snap.zoomRatio.coerceAtLeast(0.1f)) / ln(2f)).coerceIn(minOct, maxOct)
        var octVelocity = (-velocityPxPerSec / pixelsPerOctave.coerceAtLeast(24f)).coerceIn(-7.5f, 7.5f)

        velocityDecayJob?.cancel()
        animationJob?.cancel()
        animationJob =
            scope.launch(Dispatchers.Main.immediate) {
                _state.update { it.copy(isAnimating = true, isInteracting = false) }
                var lastNs = System.nanoTime()
                try {
                    while (abs(octVelocity) > 0.02f) {
                        val frameNs = awaitNextVsyncNanos()
                        val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0.002f, 0.034f)
                        lastNs = frameNs

                        currentOct = (currentOct + octVelocity * dt).coerceIn(minOct, maxOct)
                        octVelocity *= exp(-4.9f * dt)

                        val nextZoom = exp(currentOct * ln(2f)).coerceIn(minZ, maxZ)
                        val targetHw =
                            mapUiZoomToHardwareZoom(
                                uiZoom = nextZoom,
                                hwMin = _state.value.hardwareMinZoomRatio,
                                hwMax = _state.value.hardwareMaxZoomRatio,
                                isSeparateUltraWideLens = isSeparateUltraWideLens,
                                hasTrueUltraWideCapability = hasTrueUltraWideCapability,
                            )
                        _state.update {
                            it.copy(
                                zoomRatio = nextZoom,
                                linearZoom = ratioToLinearApprox(nextZoom, minZ, maxZ),
                                targetHardwareZoomRatio = targetHw,
                                zoomVelocity = octVelocity,
                            )
                        }
                        dispatchHardwareZoomToCamera(targetHw)

                        if ((currentOct <= minOct && octVelocity < 0f) ||
                            (currentOct >= maxOct && octVelocity > 0f)
                        ) {
                            break
                        }
                    }
                } finally {
                    _state.update { it.copy(isAnimating = false, zoomVelocity = 0f) }
                }
            }
    }

    /**
     * VSync-locked critically-damped spring interactor (60-120 FPS) in logarithmic octave space
     * for ultra-smooth preset pills (`0.5x` / `1x` / `2x` / `5x` / `10x`) & wheel taps.
     */
    fun animateZoomTo(
        scope: CoroutineScope,
        targetRatio: Float,
        onSettled: ((Float) -> Unit)? = null,
    ) {
        val snap = _state.value
        val minZ = snap.minZoomRatio.coerceAtLeast(0.5f)
        val maxZ = snap.maxZoomRatio.coerceAtLeast(minZ)
        val clampedTarget = targetRatio.coerceIn(minZ, maxZ)
        val start = snap.zoomRatio

        velocityDecayJob?.cancel()
        animationJob?.cancel()
        if (abs(clampedTarget - start) < 0.008f) {
            setZoomRatioImmediate(clampedTarget, 0f)
            onSettled?.invoke(clampedTarget)
            return
        }

        animationJob =
            scope.launch(Dispatchers.Main.immediate) {
                var currentOct = ln(start.coerceAtLeast(0.1f)) / ln(2f)
                val targetOct = ln(clampedTarget.coerceAtLeast(0.1f)) / ln(2f)
                var octVelocity = snap.zoomVelocity.coerceIn(-4f, 4f)
                val omega = 17.5f // Critically damped spring (~240ms settle)
                var lastNs = System.nanoTime()

                _state.update { it.copy(isAnimating = true, isInteracting = false) }
                try {
                    while (true) {
                        val frameNs = awaitNextVsyncNanos()
                        val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0.002f, 0.032f)
                        lastNs = frameNs

                        val disp = currentOct - targetOct
                        val accel = -(omega * omega) * disp - (2f * omega) * octVelocity
                        octVelocity += accel * dt
                        currentOct += octVelocity * dt

                        if (abs(currentOct - targetOct) < 0.002f && abs(octVelocity) < 0.015f) {
                            break
                        }

                        val nextZoom = exp(currentOct * ln(2f)).coerceIn(minZ, maxZ)
                        val targetHw =
                            mapUiZoomToHardwareZoom(
                                uiZoom = nextZoom,
                                hwMin = _state.value.hardwareMinZoomRatio,
                                hwMax = _state.value.hardwareMaxZoomRatio,
                                isSeparateUltraWideLens = isSeparateUltraWideLens,
                                hasTrueUltraWideCapability = hasTrueUltraWideCapability,
                            )
                        _state.update {
                            it.copy(
                                zoomRatio = nextZoom,
                                linearZoom = ratioToLinearApprox(nextZoom, minZ, maxZ),
                                targetHardwareZoomRatio = targetHw,
                                zoomVelocity = octVelocity,
                            )
                        }
                        dispatchHardwareZoomToCamera(targetHw)
                    }
                    val finalHw =
                        mapUiZoomToHardwareZoom(
                            uiZoom = clampedTarget,
                            hwMin = _state.value.hardwareMinZoomRatio,
                            hwMax = _state.value.hardwareMaxZoomRatio,
                            isSeparateUltraWideLens = isSeparateUltraWideLens,
                            hasTrueUltraWideCapability = hasTrueUltraWideCapability,
                        )
                    _state.update {
                        it.copy(
                            zoomRatio = clampedTarget,
                            linearZoom = ratioToLinearApprox(clampedTarget, minZ, maxZ),
                            targetHardwareZoomRatio = finalHw,
                            zoomVelocity = 0f,
                            isAnimating = false,
                        )
                    }
                    dispatchHardwareZoomToCamera(finalHw)
                    onSettled?.invoke(clampedTarget)
                } finally {
                    _state.update { it.copy(isAnimating = false, zoomVelocity = 0f) }
                }
            }
    }

    private fun scheduleVelocityFeather(scope: CoroutineScope) {
        velocityDecayJob?.cancel()
        velocityDecayJob =
            scope.launch(Dispatchers.Main.immediate) {
                var v = _state.value.zoomVelocity
                while (abs(v) > 0.04f && !_state.value.isInteracting && !_state.value.isAnimating) {
                    delay(16L)
                    v *= 0.62f
                    _state.update { it.copy(zoomVelocity = v) }
                }
                if (!_state.value.isInteracting && !_state.value.isAnimating) {
                    _state.update { it.copy(zoomVelocity = 0f) }
                }
            }
    }

    private suspend fun awaitNextVsyncNanos(): Long =
        suspendCancellableCoroutine { cont ->
            val callback =
                Choreographer.FrameCallback { frameTimeNanos ->
                    if (cont.isActive) {
                        cont.resume(frameTimeNanos)
                    }
                }
            Choreographer.getInstance().postFrameCallback(callback)
            cont.invokeOnCancellation {
                Choreographer.getInstance().removeFrameCallback(callback)
            }
        }

    private fun dispatchUiZoomToCamera(uiRatio: Float) {
        val snap = _state.value
        val hwRatio =
            mapUiZoomToHardwareZoom(
                uiZoom = uiRatio,
                hwMin = snap.hardwareMinZoomRatio,
                hwMax = snap.hardwareMaxZoomRatio,
                isSeparateUltraWideLens = isSeparateUltraWideLens,
                hasTrueUltraWideCapability = hasTrueUltraWideCapability,
            )
        dispatchHardwareZoomToCamera(hwRatio)
    }

    private fun dispatchHardwareZoomToCamera(hwRatio: Float) {
        val cam = activeCamera ?: return
        val nowNs = System.nanoTime()
        val stallElapsedMs = (nowNs - lastHwDispatchNs) / 1_000_000L
        if (inFlightZoomFuture && stallElapsedMs < 28L) {
            pendingHardwareZoom = hwRatio
            return
        }
        sendHardwareZoomRatio(cam, hwRatio)
    }

    private fun sendHardwareZoomRatio(cam: Camera, hwRatio: Float) {
        inFlightZoomFuture = true
        pendingHardwareZoom = null
        lastHwDispatchNs = System.nanoTime()
        val future = cam.cameraControl.setZoomRatio(hwRatio)
        future.addListener(
            {
                inFlightZoomFuture = false
                val queued = pendingHardwareZoom
                pendingHardwareZoom = null
                if (queued != null && activeCamera === cam) {
                    sendHardwareZoomRatio(cam, queued)
                }
            },
            mainExecutor,
        )
    }

    private fun ratioToLinearApprox(ratio: Float, minZ: Float, maxZ: Float): Float {
        if (maxZ <= minZ) return 0f
        val num = (1f / ratio) - (1f / minZ)
        val den = (1f / maxZ) - (1f / minZ)
        return if (abs(den) < 1e-6f) 0f else (num / den).coerceIn(0f, 1f)
    }
}
