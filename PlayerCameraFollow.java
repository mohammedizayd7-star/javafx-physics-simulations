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

public class PlayerCameraFollow extends Application {

    double playerX = 0, playerY = 0;
    double camX = 0, camY = 0;
    double vx = 0, vy = 0;

    double mass = 1;
    double k = 10; // spring stiffness
    double c = 2 * Math.sqrt(k * mass); // critical damping

    Set<KeyCode> keys = new HashSet<>();
    long lastTime = System.nanoTime();

    @Override
    public void start(Stage stage) {
        int width = 800, height = 600;
        Canvas canvas = new Canvas(width, height);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        Scene scene = new Scene(new StackPane(canvas));
        stage.setScene(scene);
        stage.setTitle("Player + Spring Camera Follow");
        stage.show();

        // Track keys
        scene.setOnKeyPressed(e -> keys.add(e.getCode()));
        scene.setOnKeyReleased(e -> keys.remove(e.getCode()));

        new AnimationTimer() {
            @Override
            public void handle(long now) {
                double dt = (now - lastTime) / 1e9;
                lastTime = now;
                if (dt > 0.05) dt = 0.05;

                // --- PLAYER MOVEMENT ---
                double speed = 200;
                if (keys.contains(KeyCode.W)) playerY -= speed * dt;
                if (keys.contains(KeyCode.S)) playerY += speed * dt;
                if (keys.contains(KeyCode.A)) playerX -= speed * dt;
                if (keys.contains(KeyCode.D)) playerX += speed * dt;

                // --- CAMERA SPRING PHYSICS ---
                double dx = camX - playerX;
                double dy = camY - playerY;

                double fx = -k * dx - c * vx;
                double fy = -k * dy - c * vy;

                double ax = fx / mass;
                double ay = fy / mass;

                vx += ax * dt;
                vy += ay * dt;

                camX += vx * dt;
                camY += vy * dt;

                // --- DRAWING ---
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, width, height);


                // grid
                gc.setStroke(Color.DARKGRAY);
                for (int i = -2000; i <= 2000; i += 100) {
                    double sx = i - camX + width / 2;
                    gc.strokeLine(sx, 0, sx, height);

                    double sy = i - camY + height / 2;
                    gc.strokeLine(0, sy, width, sy);
                }

                // player (in world)
                double screenX = playerX - camX + width / 2;
                double screenY = playerY - camY + height / 2;
                gc.setFill(Color.ORANGE);
                gc.fillOval(screenX - 10, screenY - 10, 20, 20);

                // camera center marker
                gc.setFill(Color.CYAN);
                gc.fillOval(width / 2 - 5, height / 2 - 5, 10, 10);
            }
        }.start();
    }

    public static void main(String[] args) {
        launch();
    }
}
