import javafx.application.Application;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class CenterPlayer extends Application {

    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(800, 600);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        // 🧭 Shift origin (0,0) to the center of the screen
        gc.translate(canvas.getWidth() / 2, canvas.getHeight() / 2);

        // Example: Draw axes to verify the center
        gc.setStroke(Color.GRAY);
        gc.strokeLine(-400, 0, 400, 0); // X-axis
        gc.strokeLine(0, -300, 0, 300); // Y-axis

        // Example: Draw a square centered at (0,0)
        gc.setFill(Color.RED);
        gc.fillRect(-25, -25, 50, 50); // 50x50 square at center

        Group root = new Group(canvas);
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.setTitle("Center the Player");
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
