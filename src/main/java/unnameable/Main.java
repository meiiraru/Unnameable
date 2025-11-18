package unnameable;

import cinnamon.Cinnamon;
import cinnamon.Client;
import cinnamon.gui.Screen;

public class Main {
    public static void main(String... args) {
        Cinnamon.TITLE = "Unnameable";
        Client.mainScreen = MainScreen::new;
        new Cinnamon(args).run();
    }

    private static class MainScreen extends Screen {
        @Override
        public void init() {
            super.init();
            client.queueTick(() -> new MazeWorld().init());
        }
    }
}
