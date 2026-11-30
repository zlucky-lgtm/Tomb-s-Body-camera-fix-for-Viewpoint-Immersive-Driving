package tombcarfix;

import java.lang.ref.WeakReference;
import me.zed_0xff.zombie_buddy.Patch;
import viewpoint.core.Frame;
import zombie.characters.IsoPlayer;
import zombie.vehicles.BaseVehicle;

@Patch(className = "viewpoint.input.Eye", methodName = "atHead")
public final class Patch_SeatedEyeFix {

    private static volatile boolean failed = false;
    private static boolean hasPrev = false;
    private static boolean loggedActive = false;

    private static WeakReference<IsoPlayer> lastPlayer = new WeakReference<>(null);
    private static WeakReference<BaseVehicle> lastVehicle = new WeakReference<>(null);
    private static int lastSeat = -1;
    private static long lastCallNs = 0L;

    private static float smoothX, smoothY, smoothZ, smoothLean;

    private static final float DEADZONE = 0.005f;
    private static final float DEADZONE_SQ = DEADZONE * DEADZONE;
    private static final float SMOOTH_TAU = 0.12f;
    private static final float TELEPORT_DIST_SQ = 1.0f;
    private static final long RESET_GAP_NS = 250_000_000L;

    @Patch.OnExit
    public static void exit(@Patch.AllArguments Object[] args) {
        Patch_SeatedEyeFix.apply(args);
    }

    public static void apply(Object[] args) {
        if (failed || args == null || args.length < 2 || !(args[1] instanceof Frame)) {
            return;
        }

        try {
            IsoPlayer player = IsoPlayer.getInstance();
            if (player == null || args[0] != player) {
                return;
            }

            long now = System.nanoTime();
            float dt = 1.0f / 60.0f;
            if (lastCallNs != 0L) {
                long elapsedNs = now - lastCallNs;
                if (elapsedNs > RESET_GAP_NS) {
                    reset();
                } else if (elapsedNs > 0L) {
                    dt = Math.min(0.1f, Math.max(0.001f, elapsedNs * 1.0e-9f));
                }
            }
            lastCallNs = now;

            Frame frame = (Frame) args[1];
            BaseVehicle vehicle = player.getVehicle();

            if (vehicle == null || frame.onCamera) {
                reset();
                return;
            }

            int seat = vehicle.getSeat(player);
            if (lastPlayer.get() != player || lastVehicle.get() != vehicle || lastSeat != seat) {
                hasPrev = false;
                lastPlayer = new WeakReference<>(player);
                lastVehicle = new WeakReference<>(vehicle);
                lastSeat = seat;
            }

            float ex = frame.eyeX;
            float ey = frame.eyeY;
            float ez = frame.eyeZ;
            float el = frame.eyeLean;

            if (!Float.isFinite(ex) || !Float.isFinite(ey) || !Float.isFinite(ez) || !Float.isFinite(el)) {
                return;
            }

            if (!loggedActive) {
                loggedActive = true;
                System.out.println("[TombCarCameraFix] Seated camera stabilizer v1.1.0 active.");
            }

            if (!hasPrev) {
                smoothX = ex;
                smoothY = ey;
                smoothZ = ez;
                smoothLean = el;
                hasPrev = true;
            } else {
                float dx = ex - smoothX;
                float dy = ey - smoothY;
                float dz = ez - smoothZ;
                float distSq = (dx * dx) + (dy * dy) + (dz * dz);

                if (distSq > TELEPORT_DIST_SQ) {
                    smoothX = ex;
                    smoothY = ey;
                    smoothZ = ez;
                    smoothLean = el;
                } else {
                    float alpha = 1.0f - (float) Math.exp(-dt / SMOOTH_TAU);
                    if (distSq >= DEADZONE_SQ) {
                        smoothX += dx * alpha;
                        smoothY += dy * alpha;
                        smoothZ += dz * alpha;
                    }
                    smoothLean += (el - smoothLean) * alpha;
                }
            }

            frame.eyeX = smoothX;
            frame.eyeY = smoothY;
            frame.eyeZ = smoothZ;
            frame.eyeLean = smoothLean;
        } catch (LinkageError e) {
            failed = true;
            reset();
            System.out.println("[TombCarCameraFix] Disabled safely due to incompatibility: " + e);
        } catch (Throwable t) {
            reset();
        }
    }

    private static void reset() {
        hasPrev = false;
        lastSeat = -1;
        if (lastPlayer.get() != null) {
            lastPlayer = new WeakReference<>(null);
        }
        if (lastVehicle.get() != null) {
            lastVehicle = new WeakReference<>(null);
        }
    }
}
