import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class another extends Application{
    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(600, 400);
        GraphicsContext gc = canvas.getGraphicsContext2D();


        // Background
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, 600, 400);

        // Handle mouse click
        canvas.setOnMouseClicked(e -> {
            double clickX = e.getX();
            double clickY = e.getY();
            double radius = 20;

            // draw ball at click position
            gc.setFill(Color.GREEN);
            gc.fillOval(clickX - radius, clickY - radius, radius * 2, radius * 2);
        });

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Click to Spawn Ball");
        stage.show();
    }


    public static void main(String[] args) {
        launch(); // required to start JavaFX
    }
}
