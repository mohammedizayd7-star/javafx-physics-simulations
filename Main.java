import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(600, 400);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        // Background
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, 600, 400);

        // Draw shapes
        gc.setFill(Color.RED);
        gc.fillRect(50, 50, 100, 60); // rectangle

        gc.setFill(Color.YELLOW);
        gc.fillOval(200, 50, 80, 80); // circle/oval

        gc.setStroke(Color.CYAN);
        gc.setLineWidth(4);
        gc.strokeLine(50, 200, 300, 200); // line

        gc.setFill(Color.WHITE);
        gc.fillText("Shapes on Canvas", 220, 300); // text

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Canvas Shapes");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
