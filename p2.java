import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class p2 extends Application {
    double x=400,y=300;
    double vx=0,vy=0;
    double k=8;
    double mass=1;
    double c=2*Math.sqrt(k*mass);
    double targetX=400,targetY=300;
    long lastTime=System.nanoTime();
    @Override
    public void start(Stage stage){
        Canvas canvas=new Canvas(800,600);
        GraphicsContext gc=canvas.getGraphicsContext2D();
        canvas.setOnMouseMoved(e -> {
            targetX = e.getX();
            targetY = e.getY();
        });
        new AnimationTimer(){
            @Override
                    public void handle(long now){
                double dt=(now-lastTime)/1e9;
                lastTime = now;
                if (dt>0.05)dt=0.05;
                //X axis spring
                double stretchX=x-targetX;
                double SpringForceX=-k*stretchX;
                double dampingforceX=-c*vx;
                double ax=(SpringForceX+dampingforceX)/mass;
                vx+=ax*dt;
                x+=vx*dt;
                //Y axis Spring
                double stretchY=y-targetY;
                double SpringforceY=-k*stretchY;
                double dampingforceY=-c*vy;
                double ay =(SpringforceY+dampingforceY)/mass;
                vy+= ay *dt;
                y+=vy*dt;
                //draw
                gc.setFill(Color.CADETBLUE);
                gc.fillRect(0,0,800,600);
                gc.setFill(Color.BLACK);
                gc.fillOval(targetX-6,targetY-6,12,12);
                gc.setStroke(Color.BLACK);
                gc.strokeLine(targetX,targetY,x,y);
                gc.setFill(Color.RED);
                gc.fillOval(x-14,y-14,28,28);
            }
        }.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("2D Critical Damping Follow");
        stage.show();
    }

    public static void main(String[] args) {
        launch();


    }

}
