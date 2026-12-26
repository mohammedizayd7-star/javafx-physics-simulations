import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.ArrayList;

public class newcollisiondetection extends Application {
static class Vec2{
    double x,y;
    Vec2 (double x, double y){
        this.x=x;
        this.y=y;
    }
    Vec2(Vec2 v){
        this.x=v.x;
        this.y=v.y;
    }

    Vec2 add(Vec2 v) { return new Vec2(x + v.x, y + v.y); }
    Vec2 sub(Vec2 v) { return new Vec2(x - v.x, y - v.y); }
    Vec2 scale(double s) { return new Vec2(x * s, y * s); }

    void addInplace(Vec2 v) { x += v.x; y += v.y; }
    void subInplace(Vec2 v) { x -= v.x; y -= v.y; }

    double length() { return Math.sqrt(x * x + y * y); }

    void set(double nx, double ny) { x = nx; y = ny; }
}
static class VerletParticle{
    Vec2 position;
    Vec2 prevposition;
    Vec2 accelaration;
    VerletParticle(double x,double y){
        position=new Vec2(x, y);
        prevposition=new Vec2(x,y);
        accelaration=new Vec2(0,0);
    }
    void addForce(Vec2 f){
        accelaration.addInplace(f);
    }
    void update(double dt){
        Vec2 temp=new Vec2(position);
        Vec2 displacement=position.sub(prevposition).scale(0.98);
        position.addInplace(displacement);
        position.addInplace(accelaration.scale(dt*dt));
        prevposition=temp;
        accelaration.set(0,0);
    }
}
static class Constraints{
    VerletParticle p1,p2;
    double restlength;
    Constraints(VerletParticle p1,VerletParticle p2,double restlength){
        this.p1=p1;
        this.p2=p2;
        this.restlength=restlength;
    }
    void satisfy(){
        Vec2 delta=p2.position.sub(p1.position);
        Vec2 prevdelta=p2.prevposition.sub(p1.prevposition);
        double dist=delta.length();
        if (dist<1e-6)return;
        double diff=(dist-restlength)/dist;
        Vec2 correction=delta.scale(0.5*diff);
        p1.position.addInplace(correction);
        p2.position.subInplace(correction);
        double dot = delta.x * prevdelta.x + delta.y * prevdelta.y;
        if (dot < 0) {
            double mx = (p1.position.x + p2.position.x) * 0.5;
            double my = (p1.position.y + p2.position.y) * 0.5;

            Vec2 dir = new Vec2(delta.x / dist, delta.y / dist);
            double half = restlength * 0.5;

            p1.position.set(mx - dir.x * half, my - dir.y * half);
            p2.position.set(mx + dir.x * half, my + dir.y * half);
        }
    }
}
    ArrayList<VerletParticle> particles = new ArrayList<>();
    ArrayList<Constraints> constraints = new ArrayList<>();
    
    // Note: we no longer use grabbedIndex for per-particle dragging.
    int hoveredIndex = -1;
    boolean isDragging = false;
    Vec2 mousepos = new Vec2(0, 0);

    // anchor home position
    final double anchorHomeX = 450;
    final double anchorHomeY = 150;

    // collision radius (for Method 2)
    final double particleRadius = 6.0;
    @Override
    public void start(Stage stage) {

        Canvas canvas = new Canvas(900, 900);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        createRope();
canvas.setOnMouseMoved(e -> {
    mousepos.set(e.getX(), e.getY());
        hoveredIndex = -1;
        for (int i=0;i<particles.size();i++){
            if (distance(e.getX(), e.getY(),
                    particles.get(i).position.x, particles.get(i).position.y) < 14) {
                hoveredIndex = i;
                break;
            }
        }
});
        // Start dragging the anchor when mouse pressed (anywhere)
        canvas.setOnMousePressed(e -> {
            mousepos.set(e.getX(), e.getY());
            isDragging = true;
        });

        canvas.setOnMouseDragged(e -> mousepos.set(e.getX(), e.getY()));

        // ------------------ Release ------------------
        canvas.setOnMouseReleased(e -> {
            isDragging = false;
        });
        AnimationTimer timer = new AnimationTimer() {
            long prev = 0;

            @Override
            public void handle(long now) {
                if (prev == 0) { prev = now; return; }

                double dt = (now - prev) * 1e-9;
                prev = now;

                simulate(dt);
                draw(gc);
            }
        };

        timer.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Verlet Rope with Particle Collisions & Anchor Drag");
        stage.show();
    }
void createRope(){
        int count=20;
        double startX=anchorHomeX;
        double startY=anchorHomeY;
        int spacing=25;
        for (int i=0;i<count;i++){
            particles.add(new VerletParticle(startX, startY + i * spacing));
            if (i>0){
                constraints.add(new Constraints(particles.get(i-1),particles.get(i),spacing));
            }
        }
        particles.get(0).position.set(anchorHomeX,anchorHomeY);
        particles.get(0).prevposition.set(anchorHomeX,anchorHomeY);
}
void simulate(double dt){
    for (int i = 1; i < particles.size(); i++) {
        particles.get(i).addForce(new Vec2(0, 300));
    }
for (VerletParticle p:particles)p.update(dt);
if (isDragging){
    VerletParticle anchor=particles.get(0);
    anchor.position.set(mousepos.x, mousepos.y);
    anchor.prevposition.set(mousepos.x, mousepos.y);
}
    for (int i = 0; i < 20; i++) {
        for (Constraints c : constraints) c.satisfy();
    }
solveParticleCollisions();
    if (!isDragging){
        particles.get(0).position.set(anchorHomeX,anchorHomeY);
        particles.get(0).prevposition.set(anchorHomeX,anchorHomeY);
    }
}
    void solveParticleCollisions() {
        double minDist = particleRadius * 2.0;

        int n = particles.size();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {

                // skip collisions that would move the anchor — keep anchor solid
                if (i == 0 || j == 0) continue;

                VerletParticle p1 = particles.get(i);
                VerletParticle p2 = particles.get(j);

                double dx = p2.position.x - p1.position.x;
                double dy = p2.position.y - p1.position.y;
                double dist = Math.hypot(dx, dy);
                if (dist < 1e-6) continue;

                if (dist < minDist) {
                    double overlap = minDist - dist;
                    double nx = dx / dist;
                    double ny = dy / dist;

                    double corrX = nx * (overlap * 0.5);
                    double corrY = ny * (overlap * 0.5);

                    // push each particle half the overlap away
                    p1.position.x -= corrX;
                    p1.position.y -= corrY;

                    p2.position.x += corrX;
                    p2.position.y += corrY;
                }
            }
        }
    }

    // ============================= Draw =============================
    void draw(GraphicsContext gc) {
        gc.clearRect(0, 0, 900, 900);

        gc.setStroke(Color.GRAY);
        gc.setLineWidth(3);

        // Draw constraint lines + chain links
        for (int i = 0; i < constraints.size(); i++) {
            Constraints c = constraints.get(i);

            double x1 = c.p1.position.x;
            double y1 = c.p1.position.y;
            double x2 = c.p2.position.x;
            double y2 = c.p2.position.y;

            gc.strokeLine(x1, y1, x2, y2);

            double dx = x2 - x1;
            double dy = y2 - y1;
            double dist = Math.hypot(dx, dy);
            if (dist < 1e-3) continue;

            double mx = (x1 + x2) * 0.5;
            double my = (y1 + y2) * 0.5;
            double angle = Math.atan2(dy, dx);

            if ((i % 2) == 1) angle += Math.PI / 2;

            double linkLength = c.restlength * 0.96;
            double linkWidth = Math.max(6, c.restlength * 0.22);

            gc.save();
            gc.translate(mx, my);
            gc.rotate(Math.toDegrees(angle));

            gc.setFill(Color.web("#d9d9d9"));
            gc.fillOval(-linkLength/2, -linkWidth/2, linkLength, linkWidth);

            gc.setStroke(Color.web("#6f6f6f"));
            gc.setLineWidth(2);
            gc.strokeOval(-linkLength/2, -linkWidth/2, linkLength, linkWidth);

            gc.restore();
        }

        // Hover indicator
        if (hoveredIndex != -1) {
            gc.setFill(Color.GREEN);
            VerletParticle hp = particles.get(hoveredIndex);
            gc.fillOval(hp.position.x - 6, hp.position.y - 6, 12, 12);
        }

        // Drag indicator (for anchor)
        if (isDragging) {
            gc.setFill(Color.ORANGE);
            VerletParticle ap = particles.get(0);
            gc.fillOval(ap.position.x - 8, ap.position.y - 8, 16, 16);
        }

        // Anchor (top)
        gc.setFill(Color.BLUE);
        gc.fillOval(particles.get(0).position.x - 6, particles.get(0).position.y - 6, 12, 12);
    }

    double distance(double x1, double y1, double x2, double y2) {
        return Math.sqrt((x2 - x1)*(x2 - x1) + (y2 - y1)*(y2 - y1));
    }

    public static void main(String[] args) {
        launch(args);
    }
}





