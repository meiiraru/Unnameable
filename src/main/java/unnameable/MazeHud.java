package unnameable;

import cinnamon.Client;
import cinnamon.model.GeometryHelper;
import cinnamon.render.MatrixStack;
import cinnamon.render.Window;
import cinnamon.render.batch.VertexConsumer;
import cinnamon.text.Text;
import cinnamon.utils.Alignment;
import cinnamon.utils.Maths;
import cinnamon.utils.Resource;
import cinnamon.world.Hud;

public class MazeHud extends Hud {

    public int killTicks;
    public int pick;

    @Override
    public void tick() {
        super.tick();
        if (killTicks > 0)
            killTicks--;
        if (pick > 0)
            pick--;
    }

    @Override
    public void render(MatrixStack matrices, float delta) {
        Client c = Client.getInstance();

        matrices.pushMatrix();
        matrices.translate(0, (float) Math.sin((c.ticks + delta) * 0.05f) * 10, 0);

        Window w = c.window;

        //left hand
        VertexConsumer.MAIN.consume(GeometryHelper.quad(matrices, -56, w.scaledHeight - 128, 256, 256), new Resource("unnameable", "left_paw.png"));

        //simulate the arm swinging up by translating towards the middle (-x, -y) and back (+x, +y) (0, 0)
        if (pick > 0) {
            float pd = pick - delta + 1;
            float t = pd > 5 ? (10 - pd) / 5f : pd / 5f;
            t = Maths.Easing.IN_OUT_QUAD.get(t);

            float x = Math.max(w.scaledWidth / 2f - 200, 50);
            float y = Math.max(w.scaledHeight / 2f - 128, 50);

            matrices.translate(-t * x, -t * y, 0);
        }

        //right hand
        VertexConsumer.MAIN.consume(GeometryHelper.quad(matrices, w.scaledWidth - 200, w.scaledHeight - 128, 256, 256), new Resource("unnameable", "right_paw.png"));

        if (((MazeWorld) c.world).hasBunni) {
            //animation
            matrices.pushMatrix();
            matrices.translate(w.scaledWidth - 280 + 128, w.scaledHeight - 228 + 140, 0);

            if (killTicks - 13 > 0)
                matrices.scale(1f, (killTicks - 13 - delta) / 2f, 1f);

            //bunni
            if (killTicks - 13 > 0 || killTicks == 0)
                VertexConsumer.MAIN.consume(GeometryHelper.quad(matrices, -128, -128, 256, 256), new Resource("unnameable", "bunny.png"));

            matrices.popMatrix();

            //blood
            if (killTicks > 0)
                VertexConsumer.MAIN.consume(GeometryHelper.quad(matrices, w.scaledWidth - 200, w.scaledHeight - 128, 256, 256, 0f, (float) (killTicks / 5), 1f, 1f, 1, 3), new Resource("unnameable", "blood.png"));
        }

        matrices.popMatrix();

        //score
        Text.of("\u26FC " + ((MazeWorld) c.world).score)
                        .render(VertexConsumer.MAIN, matrices, w.scaledWidth / 2f, 4f, Alignment.TOP_CENTER);

        VertexConsumer.finishAllBatches(c.camera);
    }
}
