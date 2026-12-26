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

public class moreSmoothCameraZoom extends Application {

    double playerX = 0, playerY = 0;
    double camX = 0, camY = 0;
    double vx = 0, vy = 0;

    // Zoom variables
    double zoom = 1.0, targetZoom = 1.0, zoomVel = 0;
    double targetZoomVel = 0;

    // Physics constants
    double mass = 1;
    double k = 10;
    double c = 2 * Math.sqrt(k * mass);

    double zoomK = 15;  // spring stiffness (lower = smoother)
    double zoomC = 2 * Math.sqrt(zoomK * mass); // critical damping

    Set<KeyCode> keys = new HashSet<>();
    long lastTime = System.nanoTime();

    @Override
    public void start(Stage stage) {
        int width = 800, height = 600;
        Canvas canvas = new Canvas(width, height);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        Scene scene = new Scene(new StackPane(canvas));
        stage.setScene(scene);
        stage.setTitle("Smooth Cinematic Camera Zoom (Mouse Anchored)");
        stage.show();

        // Keyboard input
        scene.setOnKeyPressed(e -> keys.add(e.getCode()));
        scene.setOnKeyReleased(e -> keys.remove(e.getCode()));

        // 🧭 Mouse scroll zoom control (mouse-centered)
        canvas.setOnScroll(e -> {
            double zoomForce = 0.1; // feel of scroll sensitivity
            if (e.getDeltaY() > 0) targetZoomVel -= zoomForce; // zoom in
            else targetZoomVel += zoomForce;                    // zoom out
            targetZoomVel = Math.max(-3, Math.min(3, targetZoomVel));

            // World coordinates of mouse before zoom
            double mouseX = e.getX();
            double mouseY = e.getY();
            double worldXBefore = camX + (mouseX - width / 2) / zoom;
            double worldYBefore = camY + (mouseY - height / 2) / zoom;

            // Apply the zoom change gradually
            targetZoom += targetZoomVel; // immediate nudge
            targetZoom = Math.max(0.4, Math.min(3.0, targetZoom));

            // World coordinates after zoom
            double worldXAfter = camX + (mouseX - width / 2) / targetZoom;
            double worldYAfter = camY + (mouseY - height / 2) / targetZoom;

            // Adjust camera so mouse world point stays fixed
            camX += (worldXBefore - worldXAfter);
            camY += (worldYBefore - worldYAfter);
        });

        new AnimationTimer() {
            @Override
            public void handle(long now) {
                double dt = (now - lastTime) / 1e9;
                lastTime = now;
                if (dt > 0.05) dt = 0.05;

                // Player movement
                double speed = 200;
                if (keys.contains(KeyCode.W)) playerY -= speed * dt;
                if (keys.contains(KeyCode.S)) playerY += speed * dt;
                if (keys.contains(KeyCode.A)) playerX -= speed * dt;
                if (keys.contains(KeyCode.D)) playerX += speed * dt;

                // Camera follow spring
                double dx = camX - playerX;
                double dy = camY - playerY;
                double fx = -k * dx - c * vx;
                double fy = -k * dy - c * vy;

                vx += fx / mass * dt;
                vy += fy / mass * dt;
                camX += vx * dt;
                camY += vy * dt;

                // Smooth target zoom inertia
                targetZoom += targetZoomVel * dt;
                targetZoomVel *= 0.85; // friction fade
                targetZoom = Math.max(0.4, Math.min(3.0, targetZoom));

                // Zoom spring damping (smooth approach)
                double dz = zoom - targetZoom;
                double fz = -zoomK * dz - zoomC * zoomVel;
                zoomVel += fz / mass * dt;
                zoom += zoomVel * dt;

                // DRAW
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, width, height);

                gc.save();
                gc.translate(width / 2, height / 2);
                gc.scale(zoom, zoom);
                gc.translate(-width / 2, -height / 2);

                // Grid
                gc.setStroke(Color.DARKGRAY);
                for (int i = -2000; i <= 2000; i += 100) {
                    double sx = i - camX + width / 2;
                    gc.strokeLine(sx, 0, sx, height);
                    double sy = i - camY + height / 2;
                    gc.strokeLine(0, sy, width, sy);
                }

                // Player
                double screenX = playerX - camX + width / 2;
                double screenY = playerY - camY + height / 2;
                gc.setFill(Color.ORANGE);
                gc.fillOval(screenX - 10, screenY - 10, 20, 20);

                gc.restore();

                // Camera center marker
                gc.setFill(Color.CYAN);
                gc.fillOval(width / 2 - 5, height / 2 - 5, 10, 10);
            }
        }.start();
    }

    public static void main(String[] args) {
        launch();
    }
}
