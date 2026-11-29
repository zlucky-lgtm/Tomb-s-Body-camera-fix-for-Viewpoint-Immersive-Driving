package tombcarfix;

import java.lang.ref.WeakReference;
import me.zed_0xff.zombie_buddy.Patch;
import viewpoint.core.Frame;
import zombie.characters.IsoPlayer;
import zombie.vehicles.BaseVehicle;

@Patch(className = "viewpoint.input.SeatedView", methodName = "level")
public final class Patch_SeatedEyeFix {

    private static volatile boolean failed = false;
    private static boolean hasPrev = false;
    private static boolean loggedActive = false;

    private static WeakReference<IsoPlayer> lastPlayer = new WeakReference<>(null);
    private static WeakReference<BaseVehicle> lastVehicle = new WeakReference<>(null);
    private static int lastSeat = -1;

    private static float smoothX, smoothY, smoothZ, smoothLean;

    private static final float DEADZONE = 0.015f;
    private static final float DEADZONE_SQ = DEADZONE * DEADZONE;
    private static final float ALPHA = 0.20f;
    private static final float TELEPORT_DIST_SQ = 1.0f;

    @Patch.OnExit
    public static void exit(@Patch.AllArguments Object[] args) {
        Patch_SeatedEyeFix.apply(args);
    }

    public static void apply(Object[] args) {
        if (failed || args == null || args.length < 1 || !(args[0] instanceof Frame)) {
            return;
        }

        try {
            Frame frame = (Frame) args[0];
            IsoPlayer player = IsoPlayer.getInstance();
            BaseVehicle vehicle = (player != null) ? player.getVehicle() : null;

            if (player == null || vehicle == null || frame.onCamera) {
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
                System.out.println("[TombCarCameraFix] Seated camera stabilizer v1.0.0 active.");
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
                } else if (distSq >= DEADZONE_SQ) {
                    smoothX += dx * ALPHA;
                    smoothY += dy * ALPHA;
                    smoothZ += dz * ALPHA;
                }

                smoothLean += (el - smoothLean) * ALPHA;
            }

            frame.eyeX = smoothX;
            frame.eyeY = smoothY;
            frame.eyeZ = smoothZ;
            frame.eyeLean = smoothLean;
        } catch (Throwable t) {
            failed = true;
            reset();
            System.out.println("[TombCarCameraFix] Disabled safely due to incompatibility: " + t);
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
