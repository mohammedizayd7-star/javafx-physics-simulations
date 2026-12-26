import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.ArrayList;

public class obstacleswrappingrope2 extends Application {

    // --------------------- VEC2 ----------------------
    static class Vec2 {
        double x, y;
        Vec2(double x, double y) { this.x = x; this.y = y; }
        Vec2(Vec2 v) { this.x = v.x; this.y = v.y; }

        Vec2 add(Vec2 v) { return new Vec2(x + v.x, y + v.y); }
        Vec2 sub(Vec2 v) { return new Vec2(x - v.x, y - v.y); }
        Vec2 scale(double s) { return new Vec2(x * s, y * s); }

        void addInplace(Vec2 v) { x += v.x; y += v.y; }
        void subInplace(Vec2 v) { x -= v.x; y -= v.y; }

        double length() { return Math.sqrt(x * x + y * y); }

        void set(double nx, double ny) { x = nx; y = ny; }
    }

    // ---------------- VERLET PARTICLE ----------------
    static class VerletParticle {
        Vec2 position;
        Vec2 prevposition;
        Vec2 accelaration;

        double mass = 1.0;    // DEFAULT MASS

        VerletParticle(double x, double y) {
            position = new Vec2(x, y);
            prevposition = new Vec2(x, y);
            accelaration = new Vec2(0, 0);
        }

        void addForce(Vec2 f) {
            accelaration.addInplace(new Vec2(f.x / mass, f.y / mass));
        }

        void update(double dt) {
            Vec2 temp = new Vec2(position);
            Vec2 displacement = position.sub(prevposition).scale(0.999);

            position.addInplace(displacement);
            position.addInplace(accelaration.scale(dt * dt));

            prevposition = temp;
            accelaration.set(0, 0);
        }

        Vec2 getVelocity() {
            return position.sub(prevposition);
        }

        void setVelocity(Vec2 v) {
            prevposition = position.sub(v);
        }
        // This allows Verlet to store and apply new velocities (like bouncing).
    }

    // --------------- DISTANCE CONSTRAINT --------------
  /*  static class Constraints {
        VerletParticle p1, p2;
        double restlength;

        Constraints(VerletParticle p1, VerletParticle p2, double restlength) {
            this.p1 = p1;
            this.p2 = p2;
            this.restlength = restlength;
        }

        void satisfy() {
            Vec2 delta = p2.position.sub(p1.position);
            double dist = delta.length();
            if (dist < 1e-6) return;

            double diff = (dist - restlength) / dist;

            // MASS-BASED CORRECTION
            double totalMass = p1.mass + p2.mass;
            double ratio1 = p2.mass / totalMass;
            double ratio2 = p1.mass / totalMass;
            double stiffness = 0.35;
            p1.position.addInplace(delta.scale(diff * stiffness * ratio1));
            p2.position.subInplace(delta.scale(diff * stiffness * ratio2));

        }
    }*/
    static class Constraints {
        VerletParticle p1, p2;
        double restlength;

        double lambda = 0;
        double compliance = 1e-9;

        Constraints(VerletParticle p1, VerletParticle p2, double restlength) {
            this.p1 = p1;
            this.p2 = p2;
            this.restlength = restlength;
        }

        void satisfy(double dt) {
            Vec2 delta = p2.position.sub(p1.position);
            double dist = delta.length();
            if (dist < 1e-6) return;

            double C = dist - restlength;
            Vec2 grad1 = delta.scale(-1.0 / dist);
            Vec2 grad2 = delta.scale( 1.0 / dist);

            double w1 = 1.0 / p1.mass;
            double w2 = 1.0 / p2.mass;

            double alphaTilde = compliance / (dt * dt);
            double denom = w1 + w2 + alphaTilde;

            double dlambda = -(C + alphaTilde * lambda) / denom;
            lambda += dlambda;

            p1.position.addInplace(grad1.scale(w1 * dlambda));
            p2.position.addInplace(grad2.scale(w2 * dlambda));
        }
    }
    // --------------- BENDING (DISTANCE-BASED) CONSTRAINT --------------
    static class BendConstraint {
        VerletParticle p1, p2;
        double restLength;

        double lambda = 0.0;
        double compliance = 1e-4; // softer than distance constraints

        BendConstraint(VerletParticle p1, VerletParticle p2, double restLength) {
            this.p1 = p1;
            this.p2 = p2;
            this.restLength = restLength;
        }

        void satisfy(double dt) {
            Vec2 delta = p2.position.sub(p1.position);
            double dist = delta.length();
            if (dist < 1e-6) return;

            // constraint: keep |p2 - p1| close to restLength
            double C = dist - restLength;

            // gradients
            Vec2 grad1 = delta.scale(-1.0 / dist);
            Vec2 grad2 = delta.scale( 1.0 / dist);

            double w1 = 1.0 / p1.mass;
            double w2 = 1.0 / p2.mass;

            double alphaTilde = compliance / (dt * dt);
            double denom = w1 + w2 + alphaTilde;

            double dlambda = -(C + alphaTilde * lambda) / denom;
            lambda += dlambda;

            p1.position.addInplace(grad1.scale(w1 * dlambda));
            p2.position.addInplace(grad2.scale(w2 * dlambda));
        }
    }
    // ----------------- ANGLE XPBD BENDING CONSTRAINT -----------------
  /*  static class AngleBendConstraint {
        VerletParticle pA, pB, pC;
        double restAngle;

        double lambda = 0.0;
        double compliance = 1e-4; // tweak like bending stiffness

        AngleBendConstraint(VerletParticle a, VerletParticle b, VerletParticle c) {
            this.pA = a;
            this.pB = b;
            this.pC = c;

            // compute rest angle at creation
            this.restAngle = computeAngle();
        }

        double computeAngle() {
            Vec2 e1 = pA.position.sub(pB.position);
            Vec2 e2 = pC.position.sub(pB.position);

            double len1 = e1.length();
            double len2 = e2.length();

            if (len1 < 1e-8 || len2 < 1e-8) return 0.0;

            e1 = e1.scale(1.0 / len1);
            e2 = e2.scale(1.0 / len2);

            double dot = e1.x * e2.x + e1.y * e2.y;
            dot = Math.max(-1.0, Math.min(1.0, dot));

            double cross = e1.x * e2.y - e1.y * e2.x;

            return Math.atan2(cross, dot); // signed angle
        }

        void satisfy(double dt) {
            // 1) compute current angle and constraint
            Vec2 e1 = pA.position.sub(pB.position);
            Vec2 e2 = pC.position.sub(pB.position);

            double len1 = e1.length();
            double len2 = e2.length();
            if (len1 < 1e-8 || len2 < 1e-8) return;

            e1 = e1.scale(1.0 / len1);
            e2 = e2.scale(1.0 / len2);

            double dot = e1.x * e2.x + e1.y * e2.y;
            dot = Math.max(-1.0, Math.min(1.0, dot));

            double cross = e1.x * e2.y - e1.y * e2.x;

            double angle = Math.atan2(cross, dot);
            double C = angle - restAngle;

            // 2) compute gradients gradA, gradB, gradC
            // NOTE: full correct formulas are quite involved;
            // conceptually they point in directions that change this angle.
            // For now, think:
            //  - gradA ~ some vector perpendicular to e1
            //  - gradC ~ some vector perpendicular to e2
            //  - gradB = -(gradA + gradC)

            Vec2 gradA;
            Vec2 gradC;

            // simple heuristic: use perpendiculars as directions of angular change
            gradA = new Vec2(-e1.y, e1.x); // rotate e1 90 deg
            gradC = new Vec2( e2.y,-e2.x); // rotate e2 -90 deg

            // normalize them
            double gaLen = gradA.length();
            double gcLen = gradC.length();
            if (gaLen > 1e-8) gradA = gradA.scale(1.0 / gaLen);
            if (gcLen > 1e-8) gradC = gradC.scale(1.0 / gcLen);

            Vec2 gradB = new Vec2(
                    -gradA.x - gradC.x,
                    -gradA.y - gradC.y
            );

            double wA = 1.0 / pA.mass;
            double wB = 1.0 / pB.mass;
            double wC = 1.0 / pC.mass;

            double alphaTilde = compliance / (dt * dt);

            double denom =
                    wA * (gradA.x * gradA.x + gradA.y * gradA.y) +
                            wB * (gradB.x * gradB.x + gradB.y * gradB.y) +
                            wC * (gradC.x * gradC.x + gradC.y * gradC.y) +
                            alphaTilde;

            if (denom < 1e-8) return;

            double dlambda = -(C + alphaTilde * lambda) / denom;
            lambda += dlambda;

            // 3) apply corrections
            pA.position.addInplace(gradA.scale(wA * dlambda));
            pB.position.addInplace(gradB.scale(wB * dlambda));
            pC.position.addInplace(gradC.scale(wC * dlambda));
        }
    }*/



    // ======================================================
// SEGMENT - SEGMENT CLOSEST POINT DISTANCE (minimal)
// ======================================================
    double segmentSegmentDistance(Vec2 p1, Vec2 p2,
                                  Vec2 p3, Vec2 p4,
                                  Vec2 closestA, Vec2 closestB)
    {
        Vec2 d1 = p2.sub(p1); // segment A direction
        Vec2 d2 = p4.sub(p3); // segment B direction
        Vec2 r  = p1.sub(p3);

        double a = d1.x*d1.x + d1.y*d1.y;   // |d1|^2
        double e = d2.x*d2.x + d2.y*d2.y;   // |d2|^2
        double f = d2.x*r.x + d2.y*r.y;

        double s, t;

        if (a <= 1e-9 && e <= 1e-9) {
            // both segments degenerate to points
            closestA.set(p1.x, p1.y);
            closestB.set(p3.x, p3.y);
            return closestA.sub(closestB).length();
        }

        if (a <= 1e-9) {
            // A is a point
            s = 0.0;
            t = f / e;
            t = Math.max(0, Math.min(1, t));
        }
        else {
            double c = d1.x*r.x + d1.y*r.y;
            if (e <= 1e-9) {
                // B is a point
                t = 0.0;
                s = Math.max(0, Math.min(1, -c / a));
            }
            else {
                double b = d1.x*d2.x + d1.y*d2.y;
                double denom = a*e - b*b;

                if (Math.abs(denom) > 1e-9) {
                    s = (b*f - c*e) / denom;
                    s = Math.max(0, Math.min(1, s));
                }
                else {
                    s = 0.0;
                }

                t = (b*s + f) / e;
                t = Math.max(0, Math.min(1, t));
            }
        }

        closestA.set(p1.x + d1.x*s, p1.y + d1.y*s);
        closestB.set(p3.x + d2.x*t, p3.y + d2.y*t);

        return closestA.sub(closestB).length();
    }




    // ------------------ VARS ---------------------------
    ArrayList<VerletParticle> particles = new ArrayList<>();
    ArrayList<Constraints> constraints = new ArrayList<>();
    ArrayList<BendConstraint> bendConstraints = new ArrayList<>();
  // ArrayList<AngleBendConstraint> angleBendConstraints = new ArrayList<>();


    // debug collections
    ArrayList<double[]> debugNormals = new ArrayList<>();
    ArrayList<double[]> debugReflected = new ArrayList<>();
    ArrayList<double[]> debugTangents = new ArrayList<>(); // tangent / sliding vectors

    int hoveredIndex = -1;
    boolean isDragging = false;
    Vec2 mousePos = new Vec2(0, 0);

    final double anchorposX = 450;
    final double anchorposY = 150;

    // Obstacles
    double obstacleX = 500;
    double obstacleY = 500;
    double obstacleRadius = 80;

    double obstacle2X = 300;
    double obstacle2Y = 400;
    double obstacle2Radius = 60;

    double bounce1 = 0.8;  // Bouncier obstacle
    double bounce2 = 0.4;  // Less bouncy obstacle

    double particleRadius = 6.0;

    // -------------------- START -------------------------
    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(900, 900);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        createRope();

        canvas.setOnMouseMoved(e -> {
            mousePos.set(e.getX(), e.getY());
            hoveredIndex = -1;
            for (int i = 0; i < particles.size(); i++) {
                if (distance(e.getX(), e.getY(),
                        particles.get(i).position.x, particles.get(i).position.y) < 14) {
                    hoveredIndex = i;
                    break;
                }
            }
        });

        canvas.setOnMousePressed(e -> {
            mousePos.set(e.getX(), e.getY());
            isDragging = true;
        });

        canvas.setOnMouseDragged(e -> mousePos.set(e.getX(), e.getY()));

        canvas.setOnMouseReleased(e -> isDragging = false);
       /* AnimationTimer timer = new AnimationTimer() {
            long prev = 0;

            @Override
            public void handle(long now) {
                if (prev == 0) { prev = now; return; }

                double dt = (now - prev) * 1e-9;
                prev = now;

                simulate(dt);
                draw(gc);
            }
        };*/

        AnimationTimer timer = new AnimationTimer() {
            long prev = 0;

            @Override
            public void handle(long now) {
                if (prev == 0) { prev = now; return; }

                double dt = (now - prev) * 1e-9;
                prev = now;

                int steps = 4; // try 4 or 5
                double subdt = dt / steps;

                for (int i = 0; i < steps; i++) {
                    simulate(subdt);
                }

                draw(gc);
            }
        };

        timer.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Rope + Heavy Weight Whip");
        stage.show();
    }

    // ------------------ CREATE ROPE -----------------------
    void createRope() {
        int count = 20;
        double startX = anchorposX;
        double startY = anchorposY;
        int spacing = 25;

        for (int i = 0; i < count; i++) {
            VerletParticle p = new VerletParticle(startX, startY + i * spacing);

            if (i == count - 1) {
                p.mass = 15;     // HEAVY WEIGHT (realistic)
            }

            particles.add(p);

            if (i > 0) {
                constraints.add(new Constraints(particles.get(i - 1),
                        particles.get(i), spacing));
            }
        }

        // pin the anchor
        particles.get(0).position.set(anchorposX, anchorposY);
        particles.get(0).prevposition.set(anchorposX, anchorposY);
        // BENDING constraints between p[i] and p[i+2] (skip one in between)
       for (int i = 0; i < particles.size() - 2; i++) {
            VerletParticle a = particles.get(i);
            VerletParticle c = particles.get(i + 2);

            double rest = a.position.sub(c.position).length();
            bendConstraints.add(new BendConstraint(a, c, rest));
        }

      /*  for (int i = 0; i < particles.size() - 2; i++) {
            VerletParticle a = particles.get(i);
            VerletParticle b = particles.get(i + 1);
            VerletParticle c = particles.get(i + 2);

            angleBendConstraints.add(new AngleBendConstraint(a, b, c));
        }*/


    }

    // -------------------- SIMULATE ------------------------
    void simulate(double dt) {

        // clear debug vectors for this frame
        debugNormals.clear();
        debugReflected.clear();
        debugTangents.clear();

        // gravity
        for (int i = 1; i < particles.size(); i++) {
            VerletParticle p = particles.get(i);
            p.addForce(new Vec2(0, 600 * p.mass));   // gravity with mass
        }

        // integrate
        for (VerletParticle p : particles) p.update(dt);

        // anchor drag
        if (isDragging) {
            VerletParticle anchor = particles.get(0);
            anchor.position.set(mousePos.x, mousePos.y);
            anchor.prevposition.set(mousePos.x, mousePos.y);
        }


        // ---------------- XPBD constraints ----------------

// reset lambdas once per frame
        for (Constraints c : constraints) {
            c.lambda = 0;
        }
        for (BendConstraint ac : bendConstraints) {
            ac.lambda = 0;
        }

// solve iteratively
        int iters = 15;
        for (int iter = 0; iter < iters; iter++) {
            // distance constraints (keep segment lengths)
            for (Constraints c : constraints) {
                c.satisfy(dt);
            }

           //  bending constraints (smooth rope curvature)
            for (BendConstraint bc : bendConstraints) {
                bc.satisfy(dt);
            }
           // for (AngleBendConstraint ac : angleBendConstraints) ac.satisfy(dt); // angle-bend
        }

        solveSelfCollision();


        for (VerletParticle p : particles) {
            Vec2 v = p.getVelocity();
            v.x *= 0.995;
            v.y *= 0.995;
            p.setVelocity(v);
        }
        VerletParticle heavy = particles.get(particles.size() - 1);
        Vec2 hv = heavy.getVelocity();
        hv.x *= 0.992;
        hv.y *= 0.992;
        heavy.setVelocity(hv);




        // collisions (also logs debug normals, tangents & reflected)
        solveObjectCollisions();

        if (!isDragging) {
            particles.get(0).position.set(anchorposX, anchorposY);
            particles.get(0).prevposition.set(anchorposX, anchorposY);
        }
    }

    // ---------------- COLLISIONS --------------------------
    void solveCircleCollision(VerletParticle p,
                              double ox, double oy,
                              double oradius,
                              double bouncefactor) {
        double dx = p.position.x - ox;
        double dy = p.position.y - oy;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist < 1e-6) return;

        double minDist = oradius + particleRadius;

        if (dist < minDist) {

            // --- 1. Push particle outside obstacle (resolve penetration) ---
            double overlap = minDist - dist;
            double nx = dx / dist;
            double ny = dy / dist;

            p.position.x += nx * overlap;
            p.position.y += ny * overlap;

            // --- 2. Velocity reflection for bounce ---
            Vec2 vel = p.getVelocity();

            // Dot product (how hard ball hits surface)
            double dot = vel.x * nx + vel.y * ny;

            if (dot < 0) {  // Only if moving INTO obstacle

                // --- Decompose into normal (hit) and sliding (tangent) parts ---
                double hitCompX = dot * nx;
                double hitCompY = dot * ny;

                double slideX = vel.x - hitCompX;
                double slideY = vel.y - hitCompY;

                // 1) Reflect normal component and apply bounce
                Vec2 reflected = new Vec2(
                        vel.x - 2 * dot * nx,
                        vel.y - 2 * dot * ny
                ).scale(bouncefactor);

                // 2) Combine reflected + slide (no extra friction yet)
                Vec2 finalVel = new Vec2(
                        reflected.x + slideX,
                        reflected.y + slideY
                );

                // 3) Light damping for stability
                finalVel.x *= 0.985;
                finalVel.y *= 0.985;

                // 4) Inject this velocity into Verlet
                p.setVelocity(finalVel);

                // === DEBUG: store reflected (BLUE) ===
                double reflectedDrawScale = 5.0;
                debugReflected.add(new double[]{
                        p.position.x,
                        p.position.y,
                        p.position.x + reflected.x * reflectedDrawScale,
                        p.position.y + reflected.y * reflectedDrawScale
                });

                // === DEBUG: store sliding (ORANGE) ===
                double slideDrawScale = 6.0;
                debugTangents.add(new double[]{
                        p.position.x,
                        p.position.y,
                        p.position.x + slideX * slideDrawScale,
                        p.position.y + slideY * slideDrawScale
                });

            } else {
                // Not hitting inward (grazing or moving away) — only show slide direction
                double hitCompX = dot * nx;
                double hitCompY = dot * ny;
                double slideX = vel.x - hitCompX;
                double slideY = vel.y - hitCompY;

                double slideDrawScale = 6.0;
                debugTangents.add(new double[]{
                        p.position.x,
                        p.position.y,
                        p.position.x + slideX * slideDrawScale,
                        p.position.y + slideY * slideDrawScale
                });
            }

            // === DEBUG: store normal vector (GREEN) ===
            double normalDrawScale = 30;
            double nxDraw = p.position.x + nx * normalDrawScale;
            double nyDraw = p.position.y + ny * normalDrawScale;

            debugNormals.add(new double[]{
                    p.position.x, p.position.y,
                    nxDraw, nyDraw
            });
        }
    }
    void solveObjectCollisions() {
        for (int i = 1; i < particles.size(); i++) {
            VerletParticle p = particles.get(i);
            solveCircleCollision(p, obstacleX, obstacleY, obstacleRadius, bounce1);
            solveCircleCollision(p, obstacle2X, obstacle2Y, obstacle2Radius, bounce2);
        }
    }
    // ======================================================
// BASIC ROPE SELF COLLISION (no barycentric, simple push)
// ======================================================
    void solveSelfCollision() {

        double thickness = 14; // rope thickness (adjust)
        double minDist = thickness;

        Vec2 closestA = new Vec2(0,0);
        Vec2 closestB = new Vec2(0,0);

        for (int i = 0; i < particles.size()-1; i++) {
            Vec2 A1 = particles.get(i).position;
            Vec2 A2 = particles.get(i+1).position;

            for (int j = i+2; j < particles.size()-1; j++) {

                // skip neighbors + avoid checking same segment twice
                if (Math.abs(i - j) <= 1) continue;

                Vec2 B1 = particles.get(j).position;
                Vec2 B2 = particles.get(j+1).position;

                double dist = segmentSegmentDistance(
                        A1, A2,
                        B1, B2,
                        closestA, closestB
                );

                if (dist < minDist) {
                    double penetration = minDist - dist;

                    // collision normal
                    double nx = (closestA.x - closestB.x) / (dist + 1e-9);
                    double ny = (closestA.y - closestB.y) / (dist + 1e-9);

                    double push = penetration * 0.5;

                    // push segment A particles
                    particles.get(i).position.x     += nx * push;
                    particles.get(i).position.y     += ny * push;

                    particles.get(i+1).position.x   += nx * push;
                    particles.get(i+1).position.y   += ny * push;

                    // push segment B particles opposite
                    particles.get(j).position.x     -= nx * push;
                    particles.get(j).position.y     -= ny * push;

                    particles.get(j+1).position.x   -= nx * push;
                    particles.get(j+1).position.y   -= ny * push;
                }
            }
        }
    }


    // --------------------- DRAW --------------------------
    void draw(GraphicsContext gc) {
        gc.clearRect(0, 0, 900, 900);

        // obstacles
        gc.setFill(Color.DARKRED);
        gc.fillOval(obstacleX - obstacleRadius, obstacleY - obstacleRadius,
                obstacleRadius * 2, obstacleRadius * 2);

        gc.setFill(Color.PURPLE);
        gc.fillOval(obstacle2X - obstacle2Radius, obstacle2Y - obstacle2Radius,
                obstacle2Radius * 2, obstacle2Radius * 2);

        // rope (constraints)
        gc.setStroke(Color.GRAY);
        gc.setLineWidth(3);
        for (Constraints c : constraints) {
            gc.strokeLine(c.p1.position.x, c.p1.position.y,
                    c.p2.position.x, c.p2.position.y);
        }

        // draw heavy weight (last particle)
        VerletParticle bottom = particles.get(particles.size() - 1);
        gc.setFill(Color.BLACK);
        gc.fillOval(bottom.position.x - 12, bottom.position.y - 12,
                24, 24);   // weight ball

        gc.setStroke(Color.WHITE);
        gc.strokeOval(bottom.position.x - 12, bottom.position.y - 12,
                24, 24);

        // anchor
        gc.setFill(Color.BLUE);
        gc.fillOval(particles.get(0).position.x - 6,
                particles.get(0).position.y - 6, 12, 12);

        // === DEBUG: Velocity vectors (RED) ===
        gc.setStroke(Color.RED);
        gc.setLineWidth(2);
        for (VerletParticle p : particles) {
            Vec2 vel = p.position.sub(p.prevposition); // velocity
            double scale = 3.0;  // length multiplier for visibility

            double x1 = p.position.x;
            double y1 = p.position.y;
            double x2 = p.position.x + vel.x * scale;
            double y2 = p.position.y + vel.y * scale;

            gc.strokeLine(x1, y1, x2, y2);
        }

        // === DEBUG: collision normals (GREEN) ===
        gc.setStroke(Color.GREEN);
        gc.setLineWidth(2);
        for (double[] n : debugNormals) {
            gc.strokeLine(n[0], n[1], n[2], n[3]);
            // draw tip circle
            gc.fillOval(n[2] - 3, n[3] - 3, 6, 6);
        }

        // === DEBUG: tangent / sliding vectors (ORANGE) ===
        gc.setStroke(Color.ORANGE);
        gc.setLineWidth(3);
        for (double[] t : debugTangents) {
            gc.strokeLine(t[0], t[1], t[2], t[3]);
            // tip marker for clarity
            gc.fillOval(t[2] - 4, t[3] - 4, 8, 8);
        }

        // === DEBUG: reflected bounce vectors (BLUE - bold & tip) ===
        gc.setStroke(Color.BLUE);
        gc.setLineWidth(3.5);
        for (double[] r : debugReflected) {
            gc.strokeLine(r[0], r[1], r[2], r[3]);
            // bold tip
            gc.setFill(Color.BLUE);
            gc.fillOval(r[2] - 4, r[3] - 4, 8, 8);
        }
    }

    double distance(double x1, double y1, double x2, double y2) {
        return Math.sqrt((x2 - x1) *
                (x2 - x1) + (y2 - y1) * (y2 - y1));
    }

    public static void main(String[] args) {
        launch(args);
    }
}