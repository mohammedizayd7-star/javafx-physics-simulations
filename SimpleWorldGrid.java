import javafx.application.Application;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.animation.AnimationTimer;

public class SimpleWorldGrid extends Application {

    private double camX = 0;
    private double camY = 0;
    private final double width = 800;
    private final double height = 600;

    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(width, height);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        Scene scene = new Scene(new Group(canvas), width, height, Color.BLACK);

        // Keyboard input to move camera
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.W) camY -= 50;
            if (e.getCode() == KeyCode.S) camY += 50;
            if (e.getCode() == KeyCode.A) camX -= 50;
            if (e.getCode() == KeyCode.D) camX += 50;
        });

        // Game loop (draws each frame)
        new AnimationTimer() {
            @Override
            public void handle(long now) {
                draw(gc);
            }
        }.start();

        stage.setTitle("Centered Grid + Camera (Zed Logic)");
        stage.setScene(scene);
        stage.show();
    }

    private void draw(GraphicsContext gc) {
        // Clear the screen
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, width, height);

        // Apply transformations
        gc.save();
        gc.translate(width / 2, height / 2);
        gc.translate(-camX, -camY);

        // Draw grid
        gc.setStroke(Color.DARKGRAY);
        for (int i = -2000; i <= 2000; i += 100) {
            gc.strokeLine(i, -2000, i, 2000);  // vertical lines
            gc.strokeLine(-2000, i, 2000, i);  // horizontal lines
        }

        // Draw axes (highlight center)
        gc.setStroke(Color.RED);
        gc.strokeLine(-2000, 0, 2000, 0);  // X-axis
        gc.strokeLine(0, -2000, 0, 2000);  // Y-axis

        // Draw player at world (0,0)
        gc.setFill(Color.YELLOW);
        gc.fillOval(-10, -10, 20, 20);

        gc.restore();

        // HUD info (drawn in screen coordinates)
        gc.setFill(Color.WHITE);
        gc.fillText("CameraX: " + camX + "   CameraY: " + camY, 10, 20);
        gc.fillText("Use W A S D to move camera", 10, 40);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
