package unnameable;

import cinnamon.model.GeometryHelper;
import cinnamon.registry.EntityRegistry;
import cinnamon.render.Camera;
import cinnamon.render.MatrixStack;
import cinnamon.render.batch.VertexConsumer;
import cinnamon.utils.Maths;
import cinnamon.world.collisions.CollisionResolver;
import cinnamon.world.collisions.CollisionResult;
import cinnamon.world.entity.Entity;
import cinnamon.world.entity.living.LivingEntity;
import cinnamon.world.entity.living.Player;
import cinnamon.world.light.Light;
import cinnamon.world.light.PointLight;
import cinnamon.world.world.World;
import cinnamon.world.world.WorldClient;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.util.UUID;

public class Bunni extends LivingEntity {

    private final Light l = new PointLight().castsShadows(true).glareIntensity(0f);

    public Bunni() {
        super(UUID.randomUUID(), null, 0.5f, 999, 1);
        l.source(getUUID());
    }

    @Override
    public void onAdded(World world) {
        super.onAdded(world);
        ((WorldClient) world).addLight(l);
    }

    @Override
    public void remove() {
        super.remove();
        ((WorldClient) getWorld()).removeLight(l);
    }

    @Override
    public void tick() {
        super.tick();
        //update light position
        l.pos(getPos()).getPos().add(0, 0.3f, 0);

        //run away from player
        MazeWorld w = (MazeWorld) getWorld();
        Player player = w.player;
        Vector3f direction = new Vector3f();
        player.getPos().sub(getPos(), direction).normalize().negate();
        Vector2f rot = Maths.dirToRot(direction);
        setRot(0f, rot.y);
        impulse(0, 1f, 1f);
    }

    @Override
    public void render(Camera camera, MatrixStack matrices, float delta) {
        super.render(camera, matrices, delta);
        l.pos(getPos(delta).add(0, 0.3f, 0));
    }

    @Override
    protected void renderModel(Camera camera, MatrixStack matrices, float delta) {
        VertexConsumer.MAIN.consume(GeometryHelper.box(matrices, -0.15f, 0, -0.15f, 0.15f, 0.3f, 0.15f, 0xFFFFFFFF));
        VertexConsumer.MAIN.consume(GeometryHelper.box(matrices, -0.13f, 0.3f, -0.05f, -0.02f, 0.6f, 0.05f, 0xFFFFFFFF));
        VertexConsumer.MAIN.consume(GeometryHelper.box(matrices, 0.02f, 0.3f, -0.05f, 0.13f, 0.6f, 0.05f, 0xFFFFFFFF));
    }

    @Override
    protected void renderTexts(MatrixStack matrices, float delta) {
        //super.renderTexts(matrices, delta);
    }

    @Override
    protected void updateAABB() {
        aabb.set(getPos()).inflate(0.15f, 0f, 0.15f, 0.15f, 0.3f, 0.15f);
    }

    @Override
    public EntityRegistry getType() {
        return EntityRegistry.UNKNOWN;
    }

    @Override
    protected void collide(Entity entity, CollisionResult result, Vector3f toMove) {
        if (entity instanceof Bunni)
            CollisionResolver.slide(result, motion, toMove);

        super.collide(entity, result, toMove);
    }

    @Override
    public boolean onAttacked(LivingEntity source) {
        if (source instanceof Player) {
            MazeWorld world = (MazeWorld) getWorld();
            if (!world.hasBunni) {
                world.setBunni(true);
                remove();
                return true;
            }
        }

        return super.onAttacked(source);
    }

    @Override
    protected void onDeath() {
        super.onDeath();
        MazeWorld world = (MazeWorld) getWorld();
        world.spawnBunni();
    }

    @Override
    protected float getJumpStrength() {
        return 0.2f;
    }
}
