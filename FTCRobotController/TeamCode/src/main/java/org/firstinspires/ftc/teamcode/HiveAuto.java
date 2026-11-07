package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

/*
 * HIVE AUTONOMOUS
 * ---------------
 * 1. Forward ~3 inches
 * 2. Turn RIGHT 90 degrees
 * 3. Forward 2 squares
 * 4. Turn LEFT 90 degrees
 * 5. Forward 1 square
 * 6. Turn LEFT 90 degrees
 * 7. Shoot all 4 balls into the hive
 * 8. Back up a couple of inches
 * 9. Drive diagonally back to the loading dock
 * 10. Park (stop and stay still)
 *
 * This assumes:
 *  - A MECANUM drivetrain (needed to drive diagonally) with 4 motors that have encoders
 *  - The Control Hub's built-in IMU (for accurate turns)
 *  - A flywheel shooter motor + a servo that pushes one ball into the flywheel at a time
 *
 * The motor/servo names below MUST match the names in your Driver Station configuration.
 */
@Autonomous(name = "Hive Auto", group = "Auto")
public class HiveAuto extends LinearOpMode {

    // ======================= SETTINGS YOU WILL TUNE =======================

    // One FTC field tile ("square") is 24 inches.
    static final double SQUARE = 24.0;

    // Encoder ticks per wheel rotation.
    //   goBILDA 312 RPM motor = 537.7   |   goBILDA 435 RPM = 384.5   |   REV HD Hex 20:1 = 560
    static final double TICKS_PER_REV = 537.7;
    // Wheel diameter in inches. goBILDA 104mm mecanum = 4.09 in, 96mm = 3.78 in
    static final double WHEEL_DIAMETER_IN = 4.09;
    static final double TICKS_PER_INCH = TICKS_PER_REV / (WHEEL_DIAMETER_IN * Math.PI);

    // Mecanum wheels slip a little when going sideways. Raise this if diagonal moves come up short.
    static final double STRAFE_CORRECTION = 1.1;

    // The robot stops everything after this many seconds (FTC autonomous is 30 seconds).
    static final double TIME_LIMIT_SECONDS = 30.0;

    static final double DRIVE_POWER = 0.5;   // 0 to 1. Start slow while testing!
    static final double TURN_POWER  = 0.4;

    // Diagonal move back to the loading dock (inches).
    //   FORWARD is + / BACKWARD is -     RIGHT is + / LEFT is -
    // Measure on your field and change these!
    static final double DIAG_FORWARD_IN = -30;  // backward 30 inches
    static final double DIAG_RIGHT_IN   = -30;  // left 30 inches

    // Shooter settings
    static final int    NUM_BALLS          = 4;
    static final double SHOOTER_VELOCITY   = 1600;  // ticks per second — tune for distance
    static final double FEEDER_REST        = 0.0;   // servo position when waiting
    static final double FEEDER_PUSH        = 0.5;   // servo position that pushes a ball in
    static final long   SPIN_UP_MS         = 1500;  // time for flywheel to reach speed
    static final long   PUSH_MS            = 300;   // time the servo stays pushed
    static final long   BETWEEN_SHOTS_MS   = 500;   // time for flywheel to recover between balls

    // ======================= HARDWARE =======================
    private DcMotor frontLeft, frontRight, backLeft, backRight;
    private DcMotorEx shooter;
    private Servo feeder;
    private IMU imu;

    // Counts the seconds since PLAY was pressed
    private final ElapsedTime matchTimer = new ElapsedTime();

    @Override
    public void runOpMode() {
        initHardware();

        telemetry.addLine("Ready! Press PLAY.");
        telemetry.update();
        waitForStart();
        matchTimer.reset();   // start the 30-second clock
        imu.resetYaw();   // the direction we face at START becomes 0 degrees

        if (!active()) return;

        // ---------- The path ----------
        drive(3, 0);                    // 1. forward 3 inches
        turnTo(-90);                    // 2. turn RIGHT 90 (right = negative angle)
        drive(2 * SQUARE, 0);           // 3. forward 2 squares
        turnTo(0);                      // 4. turn LEFT 90 (back to facing start direction)
        drive(1 * SQUARE, 0);           // 5. forward 1 square
        turnTo(90);                     // 6. turn LEFT another 90
        shootAllBalls();                // 7. shoot 4 balls into the hive
        drive(-2, 0);                   // 8. back up 2 inches
        drive(DIAG_FORWARD_IN, DIAG_RIGHT_IN); // 9. diagonal to loading dock
        park();                         // 10. park

        // Whether we finished or ran out of time, make sure everything is off.
        stopEverything();
        if (matchTimer.seconds() >= TIME_LIMIT_SECONDS) {
            telemetry.addLine("Stopped: 30 seconds are up!");
        } else {
            telemetry.addData("Autonomous done in", "%.1f seconds", matchTimer.seconds());
        }
        telemetry.update();
    }

    // ======================= 30-SECOND TIME LIMIT =======================
    /**
     * Use this instead of opModeIsActive().
     * It is true only while the OpMode is running AND we are under the time limit.
     */
    private boolean active() {
        return opModeIsActive() && matchTimer.seconds() < TIME_LIMIT_SECONDS;
    }

    /**
     * Use this instead of sleep(). It waits, but quits early if time runs out.
     */
    private void pause(long milliseconds) {
        ElapsedTime t = new ElapsedTime();
        while (active() && t.milliseconds() < milliseconds) {
            idle();
        }
    }

    /** Turn off every motor and put the feeder back. */
    private void stopEverything() {
        stopDrive();
        shooter.setVelocity(0);
        feeder.setPosition(FEEDER_REST);
    }

    // ======================= SETUP =======================
    private void initHardware() {
        frontLeft  = hardwareMap.get(DcMotor.class, "frontLeft");
        frontRight = hardwareMap.get(DcMotor.class, "frontRight");
        backLeft   = hardwareMap.get(DcMotor.class, "backLeft");
        backRight  = hardwareMap.get(DcMotor.class, "backRight");
        shooter    = hardwareMap.get(DcMotorEx.class, "shooter");
        feeder     = hardwareMap.get(Servo.class, "feeder");
        imu        = hardwareMap.get(IMU.class, "imu");

        // Left side motors usually need to be reversed so all wheels spin "forward" together.
        // If the robot spins or drives backward when it should go forward, swap these.
        frontLeft.setDirection(DcMotorSimple.Direction.REVERSE);
        backLeft.setDirection(DcMotorSimple.Direction.REVERSE);
        frontRight.setDirection(DcMotorSimple.Direction.FORWARD);
        backRight.setDirection(DcMotorSimple.Direction.FORWARD);

        for (DcMotor m : new DcMotor[]{frontLeft, frontRight, backLeft, backRight}) {
            m.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
            m.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            m.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        }

        shooter.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        feeder.setPosition(FEEDER_REST);

        // Tell the IMU how the Control Hub is mounted on your robot. CHANGE THESE to match!
        imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(
                RevHubOrientationOnRobot.LogoFacingDirection.UP,
                RevHubOrientationOnRobot.UsbFacingDirection.FORWARD)));
    }

    // ======================= DRIVING =======================
    /**
     * Drive using encoders. Works straight, sideways, or diagonal (mecanum).
     * @param forwardIn inches forward (negative = backward)
     * @param rightIn   inches right   (negative = left)
     */
    private void drive(double forwardIn, double rightIn) {
        if (!active()) return;

        int y = (int) Math.round(forwardIn * TICKS_PER_INCH);
        int x = (int) Math.round(rightIn * TICKS_PER_INCH * STRAFE_CORRECTION);

        // Mecanum wheel math
        int fl = y + x;
        int fr = y - x;
        int bl = y - x;
        int br = y + x;

        // Scale power so all wheels finish at the same time (keeps diagonals straight)
        double max = Math.max(Math.max(Math.abs(fl), Math.abs(fr)), Math.max(Math.abs(bl), Math.abs(br)));
        if (max == 0) return;

        setTarget(frontLeft, fl);
        setTarget(frontRight, fr);
        setTarget(backLeft, bl);
        setTarget(backRight, br);

        frontLeft.setPower(DRIVE_POWER * Math.abs(fl) / max);
        frontRight.setPower(DRIVE_POWER * Math.abs(fr) / max);
        backLeft.setPower(DRIVE_POWER * Math.abs(bl) / max);
        backRight.setPower(DRIVE_POWER * Math.abs(br) / max);

        ElapsedTime timer = new ElapsedTime();
        while (active() && timer.seconds() < 5 &&
                (frontLeft.isBusy() || frontRight.isBusy() || backLeft.isBusy() || backRight.isBusy())) {
            telemetry.addData("Driving", "fwd %.1f in, right %.1f in", forwardIn, rightIn);
            telemetry.update();
        }

        stopDrive();
        for (DcMotor m : new DcMotor[]{frontLeft, frontRight, backLeft, backRight}) {
            m.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        }
        pause(150); // short pause so the robot settles
    }

    private void setTarget(DcMotor m, int ticks) {
        m.setTargetPosition(m.getCurrentPosition() + ticks);
        m.setMode(DcMotor.RunMode.RUN_TO_POSITION);
    }

    /**
     * Turn to an exact heading using the IMU.
     * 0 = the direction the robot faced at start. Positive = left, negative = right.
     */
    private void turnTo(double targetDegrees) {
        ElapsedTime timer = new ElapsedTime();
        while (active() && timer.seconds() < 3) {
            double heading = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
            double error = angleWrap(targetDegrees - heading);

            if (Math.abs(error) < 1.0) break;  // close enough (within 1 degree)

            // Slow down as we get close so we don't overshoot
            double power = Math.max(0.12, Math.min(TURN_POWER, Math.abs(error) * 0.02));
            power *= Math.signum(error);

            // Positive power = turn left
            frontLeft.setPower(-power);
            backLeft.setPower(-power);
            frontRight.setPower(power);
            backRight.setPower(power);

            telemetry.addData("Turning to", targetDegrees);
            telemetry.addData("Heading", "%.1f", heading);
            telemetry.update();
        }
        stopDrive();
        pause(150);
    }

    private double angleWrap(double degrees) {
        while (degrees > 180)  degrees -= 360;
        while (degrees < -180) degrees += 360;
        return degrees;
    }

    private void stopDrive() {
        frontLeft.setPower(0);
        frontRight.setPower(0);
        backLeft.setPower(0);
        backRight.setPower(0);
    }

    // ======================= SHOOTING =======================
    private void shootAllBalls() {
        shooter.setVelocity(SHOOTER_VELOCITY);
        pause(SPIN_UP_MS);

        for (int i = 1; i <= NUM_BALLS && active(); i++) {
            telemetry.addData("Shooting ball", i);
            telemetry.update();
            feeder.setPosition(FEEDER_PUSH);
            pause(PUSH_MS);
            feeder.setPosition(FEEDER_REST);
            pause(BETWEEN_SHOTS_MS);
        }

        shooter.setVelocity(0);
    }

    // ======================= PARKING =======================
    private void park() {
        stopDrive();
        // BRAKE mode (set in initHardware) holds the robot still.
        // If you need to move into a parking zone, add a drive() here, e.g. drive(0, 6);
        feeder.setPosition(FEEDER_REST);
    }
}
