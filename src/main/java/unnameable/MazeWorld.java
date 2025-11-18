package unnameable;

import cinnamon.events.Await;
import cinnamon.gui.DebugScreen;
import cinnamon.gui.Toast;
import cinnamon.registry.MaterialRegistry;
import cinnamon.registry.TerrainRegistry;
import cinnamon.render.Camera;
import cinnamon.render.MatrixStack;
import cinnamon.render.batch.VertexConsumer;
import cinnamon.sound.SoundCategory;
import cinnamon.text.Text;
import cinnamon.utils.Alignment;
import cinnamon.utils.Resource;
import cinnamon.utils.Rotation;
import cinnamon.world.entity.Entity;
import cinnamon.world.entity.living.LocalPlayer;
import cinnamon.world.light.DirectionalLight;
import cinnamon.world.light.Light;
import cinnamon.world.light.PointLight;
import cinnamon.world.terrain.Terrain;
import cinnamon.world.world.WorldClient;
import org.joml.Vector2i;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Random;

import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_PRESS;

public class MazeWorld extends WorldClient {

    private final Light playerLight = new PointLight().castsShadows(true).intensity(0f);
    private final Light moonLight = new DirectionalLight().direction(0.3f, -1f, 0f).color(0x0000FF);

    //maze generation
    private final int cells = 10;
    private boolean[][] wallN, wallS, wallE, wallW;
    private final Random rng = new Random();

    //game state
    public int score = 0;
    public boolean hasBunni;
    public boolean bunniKill;

    public int getSize() {
        return cells;
    }

    public Vector2i worldToCell(float wx, float wz) {
        int cx = Math.max(0, Math.min(cells - 1, (int) Math.floor(wx / 3f)));
        int cz = Math.max(0, Math.min(cells - 1, (int) Math.floor(wz / 3f)));
        return new Vector2i(cx, cz);
    }

    public float cellCenterX(Vector2i c) {
        return c.x * 3f + 0.5f;
    }

    public float cellCenterZ(Vector2i c) {
        return c.y * 3f + 0.5f;
    }

    public Iterable<Vector2i> neighbors(Vector2i c) {
        ArrayList<Vector2i> list = new ArrayList<>(4);
        int x = c.x, z = c.y;
        // north
        if (z > 0 && !wallN[x][z]) list.add(new Vector2i(x, z - 1));
        // west
        if (x > 0 && !wallW[x][z]) list.add(new Vector2i(x - 1, z));
        // south
        if (z < cells - 1 && !wallS[x][z]) list.add(new Vector2i(x, z + 1));
        // east
        if (x < cells - 1 && !wallE[x][z]) list.add(new Vector2i(x + 1, z));
        return list;
    }

    @Override
    protected void tempLoad() {
        Toast.clear(Toast.ToastType.WORLD);

        //generate maze data
        generateMaze();

        //build maze from data
        for (int i = 0; i < cells; i++) {
            for (int j = 0; j < cells; j++) {
                genCell(i, j);
            }
        }

        sky.setSkyBox(new Resource("unnameable", "sky"));
        removeLight(sunLight);

        hud = new MazeHud();
        hud.init();

        //randomly add bunni entities
        for (int i = 0; i < 10; i++)
            spawnBunni();

        addLight(moonLight);
        addLight(playerLight);

        playSound(new Resource("unnameable", "ambient.ogg"), SoundCategory.AMBIENT, player.getPos()).loop(true).distance(cells * 5);
    }

    private void generateMaze() {
        int n = cells;
        wallN = new boolean[n][n];
        wallS = new boolean[n][n];
        wallE = new boolean[n][n];
        wallW = new boolean[n][n];
        boolean[][] visited = new boolean[n][n];

        //all walls up
        for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
                wallN[x][z] = true;
                wallS[x][z] = true;
                wallE[x][z] = true;
                wallW[x][z] = true;
            }
        }

        //DFS stack
        ArrayDeque<int[]> stack = new ArrayDeque<>();

        //first cell
        int sx = 0, sz = 0;
        visited[sx][sz] = true;
        stack.push(new int[]{sx, sz});

        while (!stack.isEmpty()) {
            int[] cur = stack.peek();
            int x = cur[0], z = cur[1];

            //collect neighbors
            int[][] nb = new int[4][2];
            int count = 0;

            //0 north (z-1)
            if (z > 0 && !visited[x][z - 1]) { nb[count][0] = x; nb[count][1] = z - 1; count++; }
            //1 west (x-1)
            if (x > 0 && !visited[x - 1][z]) { nb[count][0] = x - 1; nb[count][1] = z; count++; }
            //2 south (z+1)
            if (z < n - 1 && !visited[x][z + 1]) { nb[count][0] = x; nb[count][1] = z + 1; count++; }
            //3 east (x+1)
            if (x < n - 1 && !visited[x + 1][z]) { nb[count][0] = x + 1; nb[count][1] = z; count++; }

            //no neighbors
            if (count <= 0) {
                stack.pop();
                continue;
            }

            //pick random neighbor
            int pick = rng.nextInt(count);
            int nx = nb[pick][0];
            int nz = nb[pick][1];

            //remove the wall between (x,z) and (nx,nz) in both cells
            if (nz == z - 1 && nx == x) { //north
                wallN[x][z] = false;
                wallS[nx][nz] = false;
            } else if (nx == x - 1 && nz == z) { //west
                wallW[x][z] = false;
                wallE[nx][nz] = false;
            } else if (nz == z + 1 && nx == x) { //south
                wallS[x][z] = false;
                wallN[nx][nz] = false;
            } else if (nx == x + 1 && nz == z) { //east
                wallE[x][z] = false;
                wallW[nx][nz] = false;
            }

            //mark visited
            visited[nx][nz] = true;
            stack.push(new int[]{nx, nz});
        }
    }

    protected void genCell(int x, int z) {
        //floor
        Terrain floor = new Terrain(new Resource("unnameable", "models/floor.obj"), TerrainRegistry.CUSTOM);
        floor.setMaterial(MaterialRegistry.COBBLESTONE);
        floor.setPos(x * 3, 0, z * 3);
        addTerrain(floor);

        //walls
        if (wallN[x][z])
            genWall(x, z, 0);
        if (wallW[x][z])
            genWall(x, z, 1);
        if (z == cells - 1 && wallS[x][z])
            genWall(x, z, 2);
        if (x == cells - 1 && wallE[x][z])
            genWall(x, z, 3);
    }

    protected void genWall(int x, int z, int rotation) {
        Terrain wall = new Terrain(new Resource("unnameable", "models/wall2.obj"), TerrainRegistry.CUSTOM);
        wall.setMaterial(MaterialRegistry.GRASS);
        wall.setPos(x * 3, -0.5f, z * 3);
        wall.setRotation((byte) rotation);
        addTerrain(wall);
    }

    @Override
    protected void updateCamera(Entity camEntity, int cameraMode, float delta) {
        super.updateCamera(camEntity, this.cameraMode = 0, delta);
        playerLight.pos(player.getPos(delta).add(0f, player.getAABB().getDimensions().y * 0.5f, 0f));

        if (bunniKill) {
            int ticks = ((MazeHud) hud).killTicks;
            playerLight.intensity((ticks - delta) / 15f);
        }


        moonLight.glareIntensity(0f);
        moonLight.direction(0.3f, -1f, 0.3f);
        moonLight.color(0x5555FF);
        moonLight.intensity(1f);
    }

    @Override
    public void renderDebug(Camera camera, MatrixStack matrices, float delta) {
        if (DebugScreen.isActive()) {
            for (int i = 0; i < cells; i++) {
                for (int j = 0; j < cells; j++) {
                    matrices.pushMatrix();
                    matrices.translate(i * 3 + 0.5f, 1.5f, j * 3 + 0.5f);
                    matrices.scale(1 / 48f, 1 / 48f, 1 / 48f);
                    camera.billboard(matrices);
                    matrices.rotate(Rotation.Z.rotationDeg(180));
                    Text.of("{" + i + ", " + j + "}")
                            .render(VertexConsumer.WORLD_MAIN, matrices, 0, 0, Alignment.CENTER);
                    matrices.popMatrix();
                }
            }
        }

        super.renderDebug(camera, matrices, delta);
    }

    @Override
    public void respawn(boolean init) {
        player = new LocalPlayer() {
            @Override
            protected void renderModel(Camera camera, MatrixStack matrices, float delta) {
                //no model
            }
        };
        player.setPos(0.5f, 1f, 0.5f);
        player.getAbilities().godMode(false).canFly(false).canBuild(false).noclip(false);
        this.addEntity(player);
        playerLight.source(player.getUUID());
    }

    @Override
    public void mousePress(int button, int action, int mods) {
        if (hasBunni && !bunniKill && action == GLFW_PRESS) {
            if (button == GLFW_MOUSE_BUTTON_LEFT) {
                bunniKill = true;
                score++;
                ((MazeHud) hud).killTicks = 15;
                playSound(new Resource("unnameable", "murder.ogg"), SoundCategory.ENTITY, player.getPos());
                new Await(15, () -> {
                    bunniKill = false;
                    setBunni(false);
                    spawnBunni();
                });
            } else {
                Bunni buni = new Bunni();
                buni.setPos(player.getPos());
                addEntity(buni);
                setBunni(false);
            }
        }

        super.mousePress(button, action, mods);
    }

    public void setBunni(boolean hasBunni) {
        this.hasBunni = hasBunni;
        if (hasBunni) {
            playSound(new Resource("unnameable", "bunni.ogg"), SoundCategory.ENTITY, player.getPos()).pitch(1.3f);
            playerLight.intensity(5f);
            ((MazeHud) hud).pick = 10;
        } else {
            playerLight.intensity(0f);
        }
    }

    public void spawnBunni() {
        Bunni bunni = new Bunni();
        bunni.setPos(rng.nextInt(cells * 3), 0, rng.nextInt(cells * 3));
        addEntity(bunni);
    }
}
