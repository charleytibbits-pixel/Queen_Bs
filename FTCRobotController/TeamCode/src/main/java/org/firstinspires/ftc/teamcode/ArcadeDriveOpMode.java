package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.IMU;

import org.firstinspires.ftc.robotcontroller.external.samples.ImuSensor;
import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles;

@TeleOp(name = "Arcade Drive")
public class ArcadeDriveOpMode extends OpMode {

    ArcadeDrive drive = new ArcadeDrive();
    IntakeWheel intake = new IntakeWheel();
    LaunchWheel launch = new LaunchWheel();

    RevolvingDoor revolve = new RevolvingDoor();
    ImuSensor imu = new ImuSensor();
    double throttle, strafe, spin;
    boolean launchOn;
    boolean bWasPressed;   // remembers if B was already held down last loop

    // IMU (the turning sensor inside the Control Hub)
    //IMU imu;

    public void init() {
        drive.init(hardwareMap);
        intake.init(hardwareMap, telemetry);
        revolve.init(hardwareMap, telemetry);
        launch.init(hardwareMap);
        launchOn = false;
        bWasPressed = false;

        // IMU setup: Control Hub has the REV logo facing UP and the USB ports facing LEFT
        //imu = hardwareMap.get(IMU.class, "imu");
        //imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(
        //      RevHubOrientationOnRobot.LogoFacingDirection.UP,
        //    RevHubOrientationOnRobot.UsbFacingDirection.LEFT)));
        //imu.resetYaw();
    }

    public void loop() {
        throttle = gamepad1.left_stick_y * 0.5;  // forward/backward
        strafe = gamepad1.right_stick_x;   // left/right (side to side)
        spin = gamepad1.right_stick_x * 0.5;  // rotation
// Show joystick information as some other illustrative data
        telemetry.addLine("left joystick | ")
                .addData("x", gamepad1.left_stick_x)
                .addData("y", gamepad1.left_stick_y);
        telemetry.addLine("right joystick | ")
                .addData("x", gamepad1.right_stick_x)
                .addData("y", gamepad1.right_stick_y);
        drive.drive(throttle, spin);
        if (gamepad1.right_bumper) {
            intake.intake(0.8);
        } else if (gamepad1.left_bumper) {
            intake.intake(-0.5);
        } else {
            intake.intake(0);
        }
        //launch wheel code
        // Only flip launchOn at the MOMENT B is pressed, not every loop while it's held down
        if (gamepad1.b && !bWasPressed) {
            launchOn = !launchOn;
        }
        bWasPressed = gamepad1.b;

        if (gamepad1.right_trigger > 0) {
            revolve.revolve(-0.3);
        } else {
            revolve.revolve(0);
            if (gamepad1.left_trigger > 0) {
                revolve.revolve(0.3);
            } else {
                revolve.revolve(0);
            }
            int launcherTicks = launch.flywheelMotor.getCurrentPosition();
            if (launchOn == false) {
                launch.launch(0);
            } else {
                launch.launch(-0.5);
            }
            launcherTicks  = launch.flywheelMotor.getCurrentPosition();
            double ticksPerSecond = launch.flywheelMotor.getVelocity();
            double launcherRPM    = ticksPerSecond / 28 * 60;

            telemetry.addData("Launcher encoder ticks", launcherTicks);
            telemetry.addData("Launcher speed", "%.0f RPM", launcherRPM);
            // ---------- IMU check ----------
            // Turn LEFT -> Yaw goes UP.  Turn RIGHT -> Yaw goes DOWN.  Press Y to reset Yaw to 0.
            if (gamepad1.y) {
                // imu.resetYaw();
            }
            //YawPitchRollAngles angles = imu.getRobotYawPitchRollAngles();
            //telemetry.addLine("IMU | turn LEFT -> Yaw goes UP. Y = reset");
            //telemetry.addData("Yaw (heading)", "%.1f", angles.getYaw(AngleUnit.DEGREES));
            //telemetry.addData("Pitch", "%.1f", angles.getPitch(AngleUnit.DEGREES));
            //telemetry.addData("Roll", "%.1f", angles.getRoll(AngleUnit.DEGREES));
            //telemetry.addData("Launcher", launchOn ? "ON" : "OFF");
            telemetry.addData("Launcher encoder ticks", launcherTicks);
        }
    }
}