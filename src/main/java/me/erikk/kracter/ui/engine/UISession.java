package me.erikk.kracter.ui.engine;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import me.erikk.kracter.creation.CreationStage;
import me.erikk.kracter.ui.animation.AnimationManager;
import me.erikk.kracter.ui.input.UIInputAction;
import me.erikk.kracter.ui.input.UIInputManager;
import org.bukkit.Input;
import org.bukkit.event.inventory.InventoryClickEvent;

public final class UISession {

    private static final int HOLD_INITIAL_DELAY_TICKS = 4;
    private static final int HOLD_REPEAT_INTERVAL_TICKS = 2;

    private final UIEngine engine;
    private final UUID id;
    private final UIContext context;
    private final UIRenderer renderer;
    private final UIInputManager inputManager = new UIInputManager();
    private final AnimationManager animations = new AnimationManager();
    private Set<UIInputAction> previousActions = EnumSet.noneOf(UIInputAction.class);
    private int heldActionTicks;
    private boolean previousJump;
    private int selectedIndex;
    private boolean open;

    UISession(UIEngine engine, UUID id, UIContext context, UIRenderer renderer) {
        this.engine = engine;
        this.id = id;
        this.context = context;
        this.renderer = renderer;
    }

    public UUID id() { return id; }
    public UIContext context() { return context; }
    public UIRenderer renderer() { return renderer; }
    public UIEngine engine() { return engine; }
    public AnimationManager animations() { return animations; }
    public int selectedIndex() { return selectedIndex; }
    public boolean isOpen() { return open; }

    void open() {
        open = true;
        syncSelectionValues();
        renderer.open(this);
        renderer.render(this);
    }

    public void render() {
        if (open) renderer.render(this);
    }

    public void handleInput(Input input) {
        if (!open) return;
        Set<UIInputAction> current = inputManager.actions(input, context.configuration().controls());
        EnumSet<UIInputAction> pressed = EnumSet.copyOf(current);
        pressed.removeAll(previousActions);
        boolean confirmPressed = input.isJump()
                && !previousJump
                && "SPACE".equalsIgnoreCase(
                        context.configuration().controls().key(UIInputAction.CONFIRM, "SPACE"));
        previousJump = input.isJump();
        // Confirmation is handled from the raw jump transition. This keeps it
        // independent from the held-key repetition state used by WASD.
        pressed.remove(UIInputAction.CONFIRM);
        boolean changed = !current.equals(previousActions);
        previousActions = current;
        if (changed) {
            heldActionTicks = 0;
        }
        if (confirmPressed) {
            if (Boolean.TRUE.equals(context.value("native-attribute-sliders"))) {
                return;
            }
            handleAction(UIInputAction.CONFIRM);
            return;
        }
        for (UIInputAction action : pressed) {
            handleAction(action);
        }
    }

    /** Repeats only directional actions while their physical key remains held. */
    public void tick() {
        if (!open || previousActions.isEmpty()) {
            heldActionTicks = 0;
            return;
        }
        heldActionTicks++;
        if (heldActionTicks < HOLD_INITIAL_DELAY_TICKS
                || (heldActionTicks - HOLD_INITIAL_DELAY_TICKS) % HOLD_REPEAT_INTERVAL_TICKS != 0) {
            return;
        }
        for (UIInputAction action : previousActions) {
            if (isRepeatable(action)) {
                handleAction(action);
            }
        }
    }

    private boolean isRepeatable(UIInputAction action) {
        return action == UIInputAction.PREVIOUS
                || action == UIInputAction.NEXT
                || action == UIInputAction.LEFT
                || action == UIInputAction.RIGHT;
    }

    public void handleAction(UIInputAction action) {
        if (!open) return;
        syncSelectionValues();
        if (action == UIInputAction.PREVIOUS || action == UIInputAction.LEFT) {
            selectPrevious();
        } else if (action == UIInputAction.NEXT || action == UIInputAction.RIGHT) {
            selectNext();
        } else if (action == UIInputAction.BACK) {
            context.action(UIInputAction.BACK);
        } else if (action == UIInputAction.CONFIRM) {
            if (isAttributeDialog()) {
                selectNext();
            } else {
                context.action(UIInputAction.CONFIRM);
            }
        } else {
            context.action(action);
        }
    }

    public void selectNext() {
        if (context.options().isEmpty()) return;
        if (isLastAttributeSlide()) {
            context.value("selected-index", selectedIndex);
            context.value("selected-option", context.options().get(selectedIndex).id());
            context.action(UIInputAction.CONFIRM);
            return;
        }
        context.value("carousel-confirmed-option", null);
        selectedIndex = (selectedIndex + 1) % context.options().size();
        syncSelectionValues();
        renderer.render(this);
    }

    private boolean isLastAttributeSlide() {
        return isAttributeDialog()
                && selectedIndex == context.options().size() - 1;
    }

    private boolean isAttributeDialog() {
        return context.stage() == CreationStage.ATTRIBUTES
                && "DIALOG".equalsIgnoreCase(renderer.type());
    }

    public void selectPrevious() {
        if (context.options().isEmpty()) return;
        context.value("carousel-confirmed-option", null);
        selectedIndex = Math.floorMod(selectedIndex - 1, context.options().size());
        syncSelectionValues();
        renderer.render(this);
    }

    private void syncSelectionValues() {
        context.value("selected-index", selectedIndex);
        if (!context.options().isEmpty()) {
            context.value("selected-option", context.options().get(selectedIndex).id());
        }
    }

    /** Keeps the same option selected after a dynamic option list is rebuilt. */
    public void selectOption(String optionId) {
        if (optionId == null || context.options().isEmpty()) {
            return;
        }
        for (int index = 0; index < context.options().size(); index++) {
            if (optionId.equals(context.options().get(index).id())) {
                selectedIndex = index;
                context.value("selected-index", selectedIndex);
                context.value("selected-option", optionId);
                renderer.render(this);
                return;
            }
        }
    }

    public void handleClick(InventoryClickEvent event) {
        if (open) renderer.click(this, event);
    }

    void closeFromEngine() {
        if (!open) return;
        open = false;
        previousActions = EnumSet.noneOf(UIInputAction.class);
        heldActionTicks = 0;
        previousJump = false;
        animations.stopAll();
        renderer.close(this);
        context.closeRequested();
    }

    public void close() {
        engine.close(id);
    }
}
