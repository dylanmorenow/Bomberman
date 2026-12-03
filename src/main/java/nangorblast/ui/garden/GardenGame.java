package nangorblast.ui.garden;

import java.io.IOException;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.jme3.app.SimpleApplication;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseButtonTrigger;
import com.jme3.math.ColorRGBA;
import com.jme3.system.AppSettings;

import nangorblast.core.GameEngine;
import nangorblast.core.GameInitializationException;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GreenGardenSessionFactory;
import nangorblast.core.PlayMode;
import nangorblast.core.SessionFactory;
import nangorblast.input.InputHandler;
import nangorblast.input.InputKey;
import nangorblast.input.PlayerCommands;
import nangorblast.model.GameState;

public final class GardenGame extends SimpleApplication {
    private static final Map<InputKey, Integer> KEY_CODES = Map.ofEntries(
            Map.entry(InputKey.W, KeyInput.KEY_W), Map.entry(InputKey.A, KeyInput.KEY_A),
            Map.entry(InputKey.S, KeyInput.KEY_S), Map.entry(InputKey.D, KeyInput.KEY_D),
            Map.entry(InputKey.SPACE, KeyInput.KEY_SPACE), Map.entry(InputKey.ONE, KeyInput.KEY_1),
            Map.entry(InputKey.TWO, KeyInput.KEY_2), Map.entry(InputKey.THREE, KeyInput.KEY_3),
            Map.entry(InputKey.Q, KeyInput.KEY_Q), Map.entry(InputKey.ESCAPE, KeyInput.KEY_ESCAPE),
            Map.entry(InputKey.R, KeyInput.KEY_R), Map.entry(InputKey.M, KeyInput.KEY_M),
            Map.entry(InputKey.UP, KeyInput.KEY_UP), Map.entry(InputKey.LEFT, KeyInput.KEY_LEFT),
            Map.entry(InputKey.DOWN, KeyInput.KEY_DOWN), Map.entry(InputKey.RIGHT, KeyInput.KEY_RIGHT),
            Map.entry(InputKey.ENTER, KeyInput.KEY_RETURN), Map.entry(InputKey.SEVEN, KeyInput.KEY_7),
            Map.entry(InputKey.EIGHT, KeyInput.KEY_8), Map.entry(InputKey.NINE, KeyInput.KEY_9),
            Map.entry(InputKey.ZERO, KeyInput.KEY_0));
    private static final EnumSet<InputKey> MOVEMENT = EnumSet.of(InputKey.W, InputKey.A, InputKey.S, InputKey.D,
            InputKey.UP, InputKey.LEFT, InputKey.DOWN, InputKey.RIGHT);
    private final GameEngine engine;
    private final PlayMode mode;
    private final Map<InputKey, Float> held = new HashMap<>();
    private InputHandler controller;
    private GardenScene scene;
    private GardenHud hud;
    private GardenMusic music;
    private GameSnapshot preview;
    private InputKey nextKey;
    private String notice = "";
    private boolean help;

    private GardenGame(SessionFactory factory, PlayMode mode) {
        engine = new GameEngine(factory);
        this.mode = mode;
    }

    public static void launch(SessionFactory factory, PlayMode mode) {
        var game = new GardenGame(factory, mode);
        var settings = new AppSettings(true);
        settings.setTitle("Nangor Blast | Green Garden");
        settings.setResolution(1280, 720);
        settings.setSamples(4);
        settings.setVSync(true);
        settings.setFrameRate(60);
        settings.setAudioRenderer(null);
        game.setSettings(settings);
        game.setShowSettings(false);
        game.setPauseOnLostFocus(false);
        game.start();
    }

    @Override
    public void simpleInitApp() {
        setDisplayFps(false);
        setDisplayStatView(false);
        flyCam.setEnabled(false);
        viewPort.setBackgroundColor(new ColorRGBA(0.014f, 0.033f, 0.032f, 1));
        inputManager.deleteMapping(INPUT_MAPPING_EXIT);
        inputManager.setCursorVisible(true);
        controller = new InputHandler(() -> Optional.ofNullable(nextKey), engine, PlayerCommands.bindings());
        scene = new GardenScene(assetManager, rootNode, cam, viewPort);
        hud = new GardenHud(assetManager, guiNode, mode);
        music = new GardenMusic();
        hud.resize(cam.getWidth(), cam.getHeight());
        try (var demo = new GameEngine(new GreenGardenSessionFactory(null, mode))) {
            // Preview memakai layout bawaan dan tidak menjalankan simulasi.
            demo.start();
            preview = demo.snapshot();
        } catch (GameInitializationException failure) {
            throw new IllegalStateException("Preview Green Garden tidak dapat dimuat", failure);
        }
        KEY_CODES.forEach((key, code) -> {
            String mapping = "garden-" + key.name();
            inputManager.addMapping(mapping, new KeyTrigger(code));
            inputManager.addListener((ActionListener) (name, pressed, tpf) -> {
                if (pressed) {
                    handleKey(key);
                    if (MOVEMENT.contains(key)) {
                        held.put(key, 0.07f);
                    }
                } else {
                    held.remove(key);
                }
            }, mapping);
        });
        inputManager.addMapping("garden-click", new MouseButtonTrigger(MouseInput.BUTTON_LEFT));
        inputManager.addListener((ActionListener) (name, pressed, tpf) -> {
            if (pressed) {
                click(hud.click(inputManager.getCursorPosition()));
            }
        }, "garden-click");
        inputManager.addMapping("garden-music", new KeyTrigger(KeyInput.KEY_F2));
        inputManager.addListener((ActionListener) (name, pressed, tpf) -> {
            if (pressed) {
                music.toggle();
            }
        }, "garden-music");
    }

    @Override
    public void simpleUpdate(float tpf) {
        GameSnapshot frame = engine.snapshot();
        music.update(frame.state() == GameState.MENU || frame.state() == GameState.PLAYING);
        if (frame.state() == GameState.MENU) {
            scene.update(preview, tpf);
            hud.menu(help, engine.getFailureMessage().orElse(controller.getFailureMessage().orElse(notice)),
                    music.state());
        } else {
            scene.update(frame, frame.state() == GameState.PLAYING ? tpf : 0);
            hud.play(frame, music.state());
            if (frame.state() == GameState.PLAYING) {
                held.replaceAll((key, remaining) -> {
                    if (remaining <= tpf) {
                        dispatch(key);
                        return 0.07f;
                    }
                    return remaining - tpf;
                });
            }
        }
    }

    private void handleKey(InputKey key) {
        if (engine.getState() != GameState.MENU) {
            dispatch(key);
        } else if (help && (key == InputKey.ESCAPE || key == InputKey.M)) {
            help = false;
        } else if (!help) {
            switch (key) {
                case ONE -> click("start");
                case TWO -> click("help");
                case THREE -> click("exit");
                default -> { }
            }
        }
    }

    private void click(String action) {
        switch (action) {
            case "ONE", "TWO", "THREE", "SEVEN", "EIGHT", "NINE" ->
                    dispatch(InputKey.valueOf(action));
            case "start" -> {
                try {
                    engine.start();
                    engine.startLoop();
                    notice = "";
                } catch (GameInitializationException failure) {
                    notice = failure.getMessage();
                }
            }
            case "help" -> help = true;
            case "music" -> music.toggle();
            case "exit" -> stop();
            case "pause" -> dispatch(InputKey.ESCAPE);
            case "restart" -> dispatch(InputKey.R);
            case "back" -> {
                if (help) {
                    help = false;
                } else if (engine.getState() != GameState.MENU) {
                    dispatch(InputKey.M);
                }
            }
            default -> { }
        }
    }

    private void dispatch(InputKey key) {
        nextKey = key;
        try {
            controller.pollOnce();
        } catch (IOException failure) {
            throw new IllegalStateException("Input GUI gagal", failure);
        } finally {
            nextKey = null;
        }
    }

    @Override
    public void reshape(int width, int height) {
        super.reshape(width, height);
        if (scene != null) {
            scene.resize();
            hud.resize(width, height);
        }
    }

    @Override
    public void loseFocus() {
        super.loseFocus();
        enqueue(() -> {
            held.clear();
            if (engine.getState() == GameState.PLAYING) {
                engine.pause();
            }
        });
    }

    @Override
    public void destroy() {
        if (music != null) {
            music.close();
        }
        engine.close();
        super.destroy();
    }
}
