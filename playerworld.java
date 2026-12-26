import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.HashSet;
import java.util.Set;

public class playerworld extends Application {

    // ====== Player (world coords) ======
    double px = 0, py = 0;
    double vx = 0, vy = 0;

    // ====== Input Force & Physics ======
    double accelForce = 900;
    double friction = 2.5;

    double mass = 1;
    double k = 15;
    double c = 2 * Math.sqrt(k * mass);  // critical damping

    // ====== Camera ======
    double camX = 0, camY = 0;
    double camVX = 0, camVY = 0;
    double camK = 6;
    double camC = 2 * Math.sqrt(camK * mass);

    // ====== Zoom ======
    double zoom = 1.0;

    Set<KeyCode> keys = new HashSet<>();
    long lastTime = System.nanoTime();

    @Override
    public void start(Stage stage) {

        int width = 800;
        int height = 600;

        Canvas canvas = new Canvas(width, height);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        Scene scene = new Scene(new StackPane(canvas));
        stage.setScene(scene);
        stage.setTitle("World Space + Camera Follow + Grid");
        stage.show();

        // ====== Input ======
        scene.setOnKeyPressed(e -> keys.add(e.getCode()));
        scene.setOnKeyReleased(e -> keys.remove(e.getCode()));

        // Mouse world coords
        final double[] mouseWorldX = {0};
        final double[] mouseWorldY = {0};

        canvas.setOnMouseMoved(e -> {
            double mx = e.getX();
            double my = e.getY();

            // convert to world coords
            mouseWorldX[0] = camX + (mx - width / 2) / zoom;
            mouseWorldY[0] = camY + (my - height / 2) / zoom;
        });

        new AnimationTimer() {
            @Override
            public void handle(long now) {

                double dt = (now - lastTime) / 1e9;
                lastTime = now;
                if (dt > 0.05) dt = 0.05;

                // ====== Acceleration from WASD ======
                double ax = 0, ay = 0;
                if (keys.contains(KeyCode.W)) ay -= accelForce;
                if (keys.contains(KeyCode.S)) ay += accelForce;
                if (keys.contains(KeyCode.A)) ax -= accelForce;
                if (keys.contains(KeyCode.D)) ax += accelForce;

                // ====== Apply acceleration ======
                vx += ax * dt;
                vy += ay * dt;

                // ====== Friction ======
                vx -= vx * friction * dt;
                vy -= vy * friction * dt;

                // ====== Damping when no input ======
                if (ax == 0 && ay == 0) {
                    double fx = -k * vx - c * vx;
                    double fy = -k * vy - c * vy;
                    vx += fx / mass * dt;
                    vy += fy / mass * dt;
                }

                // ====== Update player position ======
                px += vx * dt;
                py += vy * dt;

                // ====== Camera follow ======
                double dx = camX - px;
                double dy = camY - py;

                double fcx = -camK * dx - camC * camVX;
                double fcy = -camK * dy - camC * camVY;

                camVX += fcx / mass * dt;
                camVY += fcy / mass * dt;

                camX += camVX * dt;
                camY += camVY * dt;

                // ====== Angle toward mouse ======
                double angle = Math.atan2(mouseWorldY[0] - py, mouseWorldX[0] - px);

                // ====== DRAW ======
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, width, height);

                gc.save();

                // CAMERA TRANSFORM
                gc.translate(width / 2, height / 2);
                gc.scale(zoom, zoom);
                gc.translate(-camX, -camY);

                // ====== Draw world grid ======
                gc.setStroke(Color.DARKGRAY);
                gc.setLineWidth(1 / zoom);

                for (int i = -5000; i <= 5000; i += 100) {
                    gc.strokeLine(i, -5000, i, 5000);
                    gc.strokeLine(-5000, i, 5000, i);
                }

                // ====== Draw camera marker (in world coords) ======
                gc.setFill(Color.WHITE);
                gc.fillOval(camX - 5, camY - 5, 10, 10);

                // ====== Draw player ======
                gc.save();
                gc.translate(px, py);
                gc.rotate(Math.toDegrees(angle));
                gc.setFill(Color.CYAN);
                gc.fillRect(-15, -15, 30, 30);
                gc.restore();

                gc.restore();
            }
        }.start();
    }

    public static void main(String[] args) {
        launch();
    }
}
