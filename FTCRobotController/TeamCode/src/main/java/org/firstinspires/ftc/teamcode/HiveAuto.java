package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.util.ElapsedTime;

/*
 * Encoder-based autonomous for a 2-motor drivetrain (tank style, no IMU needed).
 * One motor drives the back-left wheel, one drives the back-right wheel.
 *
 * BEFORE RUNNING:
 *   1. Each drive motor's ENCODER cable must be plugged into the encoder port
 *      right next to that motor's power port on the hub.
 *   2. Change the motor names below to match your robot configuration exactly.
 *   3. Fill in the numbers in the "EDIT THESE" section.
 *   4. Put the robot on blocks (wheels off the ground) for the first test.
 */
@Autonomous(name = "HiveAuto", group = "Auto")
public class HiveAuto extends LinearOpMode {

    // ======================= EDIT THESE TO MATCH YOUR ROBOT =======================

    // Encoder ticks for ONE full turn of the motor's output shaft.
    //   goBILDA Yellow Jacket 312 RPM = 537.7     goBILDA 435 RPM = 384.5
    //   goBILDA Yellow Jacket 223 RPM = 751.8     REV HD Hex 20:1 = 560
    //   REV HD Hex 40:1 = 1120                    REV Core Hex = 288
    // goBILDA 5203 series: CHECK the last 4 digits of the part number on your motor's label.
    //   ...-0005 (1150 RPM) = 145.1    ...-0014 (435 RPM) = 384.5    ...-0019 (312 RPM) = 537.7
    //   ...-0027 (223 RPM) = 751.8     ...-0051 (117 RPM) = 1425.1   ...-0071 (84 RPM)  = 1993.6
    static final double TICKS_PER_MOTOR_REV = 537.7;  // set for 312 RPM - change if yours is different

    // If gears/belts/chain sit between the motor and the wheel, put the ratio here.
    // Motor connected straight to the wheel = 1.0
    static final double DRIVE_GEAR_REDUCTION = 1.0;

    // Wheel diameter in inches. REV 90mm traction/omni = 3.54, REV 75mm = 2.95,
    // goBILDA 96mm = 3.78, goBILDA 104mm = 4.09
    static final double WHEEL_DIAMETER_INCHES = 96.0 / 25.4;  // your 96mm wheels

    // Distance between the left and right driven wheels (center to center), in inches.
    // Measure it, then TUNE it with the 360-degree turn test.
    static final double TRACK_WIDTH_INCHES = 14.0;  // your measured 14 inches - tune with the turn test

    // ----- Shooter settings (tune these on the field) -----
    static final double LAUNCH_POWER     = 0.5;   // flywheel power, 0 to 1. Lower it if shots fly too far.
    static final long   SPIN_UP_MS       = 5000;;  // time for the flywheel to reach full speed before the first ball
    static final double FEEDER_POWER     = -1.0;   // revolving door speed. Make it -1.0 if it spins the wrong way.
    static final long   FEED_ONE_BALL_MS = 1000;   // how long the door turns to push ONE ball in
    static final long   RECOVER_MS       = 600;   // pause between balls so the flywheel speeds back up
    static final int    BALL_COUNT       = 4;

    static final double DRIVE_SPEED = 0.5;
    static final double TURN_SPEED  = 0.35;

    LaunchWheel launch = new LaunchWheel ();

    // =============================================================================

    static final double TICKS_PER_INCH =
            (TICKS_PER_MOTOR_REV * DRIVE_GEAR_REDUCTION) / (WHEEL_DIAMETER_INCHES * Math.PI);

    private DcMotor leftDrive, rightDrive;
    private DcMotor launchMotor;
    private CRServo feeder;
    private final IntakeWheel intakeWheel = new IntakeWheel();  // uses the IntakeWheel.java file
    private final ElapsedTime timer = new ElapsedTime();

    @Override
    public void runOpMode() {
        // Names must match your Driver Hub configuration EXACTLY.
        leftDrive  = hardwareMap.get(DcMotor.class, "left_motor");
        rightDrive = hardwareMap.get(DcMotor.class, "right_motor");

        // One side must be reversed so "forward" spins both wheels forward.
        // If the robot spins in place when told to drive straight, swap these two.
        leftDrive.setDirection(DcMotorSimple.Direction.FORWARD);
        rightDrive.setDirection(DcMotorSimple.Direction.REVERSE);

        for (DcMotor m : new DcMotor[]{leftDrive, rightDrive}) {
            m.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
            m.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            m.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        }

        // Shooter hardware. Names must match the configuration EXACTLY (capital letters count).
        //launchMotor = hardwareMap.get(DcMotor.class, "Launch_motor");
        feeder      = hardwareMap.get(CRServo.class, "crServo");
        //launchMotor.setDirection(DcMotorSimple.Direction.FORWARD); // swap to REVERSE if the flywheel spins backward
        //launchMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT); // let the flywheel coast to a stop
        feeder.setPower(0);

        // Intake (set up inside IntakeWheel.java, motor name "IntakeWheel")
        intakeWheel.init(hardwareMap, telemetry);

        launch.init(hardwareMap);


        telemetry.addData("Status", "Ready. Encoders reset.");
        telemetry.addData("Ticks per inch", "%.1f", TICKS_PER_INCH);
        telemetry.update();

        waitForStart();

        // ===================== YOUR AUTONOMOUS PATH GOES HERE =====================
        // Positive inches = forward.  Positive degrees = turn LEFT.
        drive(-8, DRIVE_SPEED, 5.5);    // forward 20 inches
        shootBalls();
        turn(-110, TURN_SPEED, 4);      // turn right 90 degrees1
        drive(6, DRIVE_SPEED, 4);    // forward 24 inches
        turn(-90, TURN_SPEED, 4);     // turn left 90 degrees
        drive(85, DRIVE_SPEED, 4);    // forward 24 inches
        //turn(-110, TURN_SPEED, 4);      // turn right 110 degrees
        //drive(2, DRIVE_SPEED, 4);    // forward 24 inches

                          // shoot all four balls into the hive
        // ==========================================================================

        telemetry.addData("Status", "Path complete");
        telemetry.update();
        sleep(1000);
    }

    /**
     * Shoots all four balls into the hive:
     * spin up the flywheel, then turn the revolving door to push in one ball at a time,
     * pausing between balls so the flywheel gets back to full speed.
     */
    public void shootBalls() {
        if (!opModeIsActive()) return;

        // 1. Spin up the flywheel
       // launchMotor.setPower(LAUNCH_POWER);
        telemetry.addData("Status", "Spinning up flywheel");
        telemetry.update();
        launch.launch(-1500);

        sleep(SPIN_UP_MS);

        // 2. Turn on the intake so it keeps pushing balls toward the revolving door
        intakeWheel.intake(IntakeWheel.INTAKE_SPEED);

        // 3. Feed the balls one at a time
        for (int ball = 1; ball <= BALL_COUNT && opModeIsActive(); ball++) {
            telemetry.addData("Status", "Shooting ball %d of %d", ball, BALL_COUNT);
            telemetry.update();

            feeder.setPower(FEEDER_POWER);   // turn the door
            sleep(FEED_ONE_BALL_MS);
            feeder.setPower(0);              // stop the door
            sleep(RECOVER_MS);               // let the flywheel speed back up
        }

        // 4. Turn everything off
        feeder.setPower(0);
        intakeWheel.intake(IntakeWheel.MOTOR_OFF);
        //imu.setPower(0);
        launch.launch(0);

    }

    /** Drive straight. Positive = forward, negative = backward. */
    public void drive(double inches, double speed, double timeoutSeconds) {
        int t = (int) Math.round(inches * TICKS_PER_INCH);
        moveByTicks(t, t, speed, timeoutSeconds);
    }

    /** Turn in place. Positive degrees = left (counter-clockwise), negative = right. */
    public void turn(double degrees, double speed, double timeoutSeconds) {
        double arcInches = Math.PI * TRACK_WIDTH_INCHES * (degrees / 360.0);
        int t = (int) Math.round(arcInches * TICKS_PER_INCH);
        // Left wheel goes backward, right wheel goes forward to turn left.
        moveByTicks(-t, t, speed, timeoutSeconds);
    }

    /** Moves each side by its own number of ticks, then stops. */
    private void moveByTicks(int leftTicks, int rightTicks, double speed, double timeoutSeconds) {
        if (!opModeIsActive()) return;

        leftDrive.setTargetPosition(leftDrive.getCurrentPosition() + leftTicks);
        rightDrive.setTargetPosition(rightDrive.getCurrentPosition() + rightTicks);

        leftDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);
        rightDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);

        timer.reset();
        leftDrive.setPower(Math.abs(speed));
        rightDrive.setPower(Math.abs(speed));

        // Keep going until a wheel reaches its target, time runs out, or Stop is pressed.
        while (opModeIsActive()
                && timer.seconds() < timeoutSeconds
                && leftDrive.isBusy() && rightDrive.isBusy()) {

            telemetry.addData("Target  L R", "%d %d",
                    leftDrive.getTargetPosition(), rightDrive.getTargetPosition());
            telemetry.addData("Current L R", "%d %d",
                    leftDrive.getCurrentPosition(), rightDrive.getCurrentPosition());
            telemetry.update();
        }

        leftDrive.setPower(0);
        rightDrive.setPower(0);
        leftDrive.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        rightDrive.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        sleep(150); // short pause so the robot settles before the next move
    }
}