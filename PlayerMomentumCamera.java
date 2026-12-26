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

public class PlayerMomentumCamera extends Application {

    // --- Player variables ---
    double playerX = 0, playerY = 0;
    double vx = 0, vy = 0; // velocity
    double ax = 0, ay = 0; // acceleration

    // --- Camera variables ---
    double camX = 0, camY = 0;
    double camVx = 0, camVy = 0;
    double k =30;// spring stiffness
    double mass=1.3;
    double c = 2* Math.sqrt(k * mass); // critical damping

    // --- Movement parameters ---
    double force = 900;   // push force when pressing keywwwwwwwwww
    double friction = 0.97; // how quickly player slows down
    double lookAheadFactor = 0.8; // how far camera leads player movement

    // --- Timing and input ---
    Set<KeyCode> keys = new HashSet<>();
    long lastTime = System.nanoTime();

    @Override
    public void start(Stage stage) {
        int width = 800, height = 600;
        Canvas canvas = new Canvas(width, height);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        Scene scene = new Scene(new StackPane(canvas));
        stage.setScene(scene);
        stage.setTitle("Player Momentum + Look-Ahead Camera");
        stage.show();

        // Track key presses
        scene.setOnKeyPressed(e -> keys.add(e.getCode()));
        scene.setOnKeyReleased(e -> keys.remove(e.getCode()));

        new AnimationTimer() {
            @Override
            public void handle(long now) {
                double dt = (now - lastTime) / 1e9;
                lastTime = now;
                if (dt > 0.05) dt = 0.05;

                // --- Player Input Forces ---
                double fx = 0, fy = 0;
                if (keys.contains(KeyCode.W)) fy -= force;
                if (keys.contains(KeyCode.S)) fy += force;
                if (keys.contains(KeyCode.A)) fx -= force;
                if (keys.contains(KeyCode.D)) fx += force;

                // --- Player Physics ---
                ax = fx / mass;
                ay = fy / mass;

                vx += ax * dt;
                vy += ay * dt;

                // Apply friction (air resistance)
                vx *= friction;
                vy *= friction;

                playerX += vx * dt;
                playerY += vy * dt;

                // --- Camera Look-Ahead Target ---
                double targetX = playerX + vx * lookAheadFactor;
                double targetY = playerY + vy * lookAheadFactor;

                // --- Camera Spring Physics ---
                double dx = camX - targetX;
                double dy = camY - targetY;

                double fxCam = -k * dx - c * camVx;
                double fyCam = -k * dy - c * camVy;

                double axCam = fxCam / mass;
                double ayCam = fyCam / mass;

                camVx += axCam * dt;
                camVy += ayCam * dt;

                camX += camVx * dt;
                camY += camVy * dt;

                // --- Drawing ---
                gc.setFill(Color.BLACK);
                gc.fillRect(0, 0, width, height);

                // Centered zoomed world view
                gc.save();
                gc.translate(width / 2, height / 2);
                gc.translate(-camX, -camY);

                // Grid for motion context
                gc.setStroke(Color.DARKGRAY);
                for (int i = -2000; i <= 2000; i += 100) {
                    gc.strokeLine(i, -2000, i, 2000);
                    gc.strokeLine(-2000, i, 2000, i);
                }
                // Player
                gc.setFill(Color.ORANGE);
                gc.fillOval(playerX - 15, playerY - 15, 30, 30);

                gc.restore();

                // Camera Center Marker
                gc.setFill(Color.CYAN);
                gc.fillOval(width / 2 - 5, height / 2 - 5, 10, 10);
            }
        }.start();
    }

    public static void main(String[] args) {
        launch();
    }
}
