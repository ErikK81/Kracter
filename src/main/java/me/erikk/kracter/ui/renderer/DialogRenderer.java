package me.erikk.kracter.ui.renderer;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import me.erikk.kracter.creation.CreationStage;
import me.erikk.kracter.ui.canvas.CanvasCompiler;
import me.erikk.kracter.ui.canvas.CanvasDefinition;
import me.erikk.kracter.ui.component.UIOption;
import me.erikk.kracter.ui.config.UIStageConfig;
import me.erikk.kracter.ui.engine.UIRenderer;
import me.erikk.kracter.ui.engine.UISession;
import me.erikk.kracter.ui.input.UIInputAction;
import me.erikk.kracter.ui.resourcepack.GlyphRegistry;
import me.erikk.kracter.ui.resourcepack.GlyphRegistration;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import io.papermc.paper.dialog.DialogResponseView;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;

/** Renders a UI using the native Minecraft dialog available in modern Paper clients. */
public final class DialogRenderer implements UIRenderer {

    private static final ClickCallback.Options CALLBACK_OPTIONS = ClickCallback.Options.builder()
            .uses(1)
            .lifetime(Duration.ofMinutes(10))
            .build();

    private final Map<UISession, Dialog> dialogs = new HashMap<>();
    private final CanvasCompiler canvasCompiler;

    public DialogRenderer() { this(null); }

    public DialogRenderer(GlyphRegistry glyphs) {
        this.canvasCompiler = new CanvasCompiler(glyphs);
    }

    @Override
    public String type() {
        return "DIALOG";
    }

    @Override
    public void open(UISession session) {
        // The dialog is sent by render(), after the session has been registered.
    }

    @Override
    public void render(UISession session) {
        renderCanvas(session, null);
    }

    public void renderCanvas(UISession session, CanvasDefinition canvas) {
        if (session.context().stage() == CreationStage.ATTRIBUTES) {
            renderAttributeSlide(session, canvas);
            return;
        }
        renderSelection(session, canvas);
    }

    private void renderSelection(UISession session, CanvasDefinition canvas) {
        UIStageConfig.DialogSettings settings = dialogSettings(session, canvas);
        Component title = Component.text(session.context().stage().displayName(), NamedTextColor.AQUA);
        String selected = selectedOption(session);
        String current = "Nenhuma opção selecionada";
        if (!"null".equals(selected)) {
            current = "Atual: " + pretty(selected.replaceFirst("^[^:]+:", ""));
        }

        List<ActionButton> actions = new java.util.ArrayList<>(session.context().options().stream()
                .map(option -> optionButton(session, option, selected, settings.buttonWidth()))
                .toList());
        actions.add(confirmButton(session, settings.buttonWidth()));
        ActionButton back = button(
                Component.text("Voltar", NamedTextColor.RED),
                Component.text("Retorna ao painel principal", NamedTextColor.GRAY),
                audience -> {
                    if (session.isOpen()) {
                        session.context().action(UIInputAction.BACK);
                    }
                }, settings.buttonWidth());

        Component body = canvas == null
                ? Component.text("Escolha uma opção.\n" + current, NamedTextColor.GRAY)
                : canvasCompiler.compile(canvas, session.context());
        show(session, title, body, actions, back, settings);
    }

    private void renderAttributeSlide(UISession session, CanvasDefinition canvas) {
        UIStageConfig.DialogSettings settings = dialogSettings(session, canvas);
        List<UIOption> options = session.context().options();
        if (options.isEmpty()) {
            show(session,
                    Component.text("Atributos", NamedTextColor.AQUA),
                    Component.text("Nenhum atributo configurado.", NamedTextColor.GRAY),
                    List.of(), backButton(session, settings.buttonWidth()), settings,
                    DialogBase.DialogAfterAction.CLOSE);
            return;
        }

        int index = Math.floorMod(session.selectedIndex(), options.size());
        UIOption option = options.get(index);
        String id = option.id().substring("attribute:".length());
        int value = session.context().progress().attributes().getOrDefault(id, 0);
        int maximum = optionLimitValue(session, id);
        String limit = optionLimit(session, id);
        int remaining = remainingPoints(session);
        String progress = progressBar(value, maximum);
        Component title = Component.text("Atributos" + "  " + options.size() + " sliders", NamedTextColor.AQUA);
        Component body = canvas == null
                ? Component.text(attributeCanvas(settings, id, value, limit, remaining, progress), NamedTextColor.GRAY)
                : canvasCompiler.compile(canvas, session.context());

        List<ActionButton> actions = List.of(
                button(Component.text("Limpar", NamedTextColor.RED),
                        Component.text("Zera todos os atributos", NamedTextColor.GRAY),
                        audience -> invoke(session, option, UIInputAction.RESET, 0), settings.buttonWidth()),
                inputConfirmButton(session, settings.buttonWidth())
        );
        session.context().value("native-attribute-sliders", true);
        List<DialogInput> inputs = options.stream().map(attribute -> {
            String attributeId = attribute.id().substring("attribute:".length());
            float maximumValue = optionLimitValue(session, attributeId);
            float initialValue = Math.max(0.0f, Math.min(maximumValue,
                    session.context().progress().attributes().getOrDefault(attributeId, 0).floatValue()));
            return (DialogInput) DialogInput.numberRange(
                            attributeId,
                            Component.text(pretty(attributeId), NamedTextColor.RED),
                            0.0f,
                            maximumValue)
                    .initial(initialValue)
                    .step(1.0f)
                    .width(300)
                    .build();
        }).toList();
        // This dialog contains both editing actions and the final confirmation
        // action. NONE keeps the native screen alive while an edit causes a
        // replacement dialog to be sent. Successful confirmation closes the
        // UI session explicitly through UIManager/closeDialog().
        show(session, title, body, actions, backButton(session, settings.buttonWidth()), settings, inputs,
                "MULTI_ACTION".equals(settings.mode())
                        ? DialogBase.DialogAfterAction.NONE
                        : dialogAfterAction(settings));
    }

    private String selectedOption(UISession session) {
        if (session.context().stage() == CreationStage.RACE) {
            String race = session.context().progress().raceId();
            return race == null ? "null" : "race:" + race;
        }
        if (!session.context().options().isEmpty()) {
            return session.context().options().get(session.selectedIndex()).id();
        }
        return "null";
    }

    private UIStageConfig.DialogSettings dialogSettings(UISession session, CanvasDefinition canvas) {
        UIStageConfig.DialogSettings settings = session.context().configuration().dialog();
        if (canvas == null) return settings;
        return new UIStageConfig.DialogSettings(
                Math.max(200, Math.min(1024, canvas.width())),
                settings.columns(),
                settings.buttonWidth(),
                canvas.id(),
                settings.mode()
        );
    }

    @Override
    public void close(UISession session) {
        // Do not let a stale session close a dialog belonging to a newer
        // session for the same player. UIEngine may replace sessions in the
        // same tick while a previous custom-click callback is still in flight.
        if (dialogs.remove(session) != null) {
            session.context().player().closeDialog();
        }
    }

    private void show(
            UISession session,
            Component title,
            Component body,
            List<ActionButton> actions,
            ActionButton exit,
            UIStageConfig.DialogSettings settings
    ) {
        show(session, title, body, actions, exit, settings, List.of(), dialogAfterAction(settings));
    }

    private void show(
            UISession session,
            Component title,
            Component body,
            List<ActionButton> actions,
            ActionButton exit,
            UIStageConfig.DialogSettings settings,
            List<DialogInput> inputs
    ) {
        show(session, title, body, actions, exit, settings, inputs, dialogAfterAction(settings));
    }

    private void show(
            UISession session,
            Component title,
            Component body,
            List<ActionButton> actions,
            ActionButton exit,
            UIStageConfig.DialogSettings settings,
            DialogBase.DialogAfterAction afterAction
    ) {
        show(session, title, body, actions, exit, settings, List.of(), afterAction);
    }

    private void show(
            UISession session,
            Component title,
            Component body,
            List<ActionButton> actions,
            ActionButton exit,
            UIStageConfig.DialogSettings settings,
            List<DialogInput> inputs,
            DialogBase.DialogAfterAction afterAction
    ) {
        if (!session.isOpen()) return;
        DialogBase base = DialogBase.builder(title)
                .canCloseWithEscape(false)
                .pause(false)
                .afterAction(afterAction)
                .body(List.of(DialogBody.plainMessage(body, settings.width())))
                .inputs(inputs)
                .build();
        Dialog dialog = Dialog.create(factory -> factory.empty()
                .base(base)
                .type(dialogType(actions, exit, settings)));
        dialogs.put(session, dialog);
        session.context().player().showDialog(dialog);
    }

    private DialogBase.DialogAfterAction dialogAfterAction(UIStageConfig.DialogSettings settings) {
        return switch (settings.mode()) {
            // These dialog types contain only an exit/yes/no decision. The
            // client can close them immediately after the action.
            case "NOTICE", "CONFIRMATION" -> DialogBase.DialogAfterAction.CLOSE;
            // MULTI_ACTION is also used for selection and attribute editing,
            // where some buttons must keep the stage open. A successful stage
            // transition closes the session explicitly via closeDialog().
            default -> DialogBase.DialogAfterAction.NONE;
        };
    }

    private io.papermc.paper.registry.data.dialog.type.DialogType dialogType(
            List<ActionButton> actions,
            ActionButton exit,
            UIStageConfig.DialogSettings settings
    ) {
        return switch (settings.mode()) {
            case "NOTICE" -> DialogType.notice(exit);
            case "CONFIRMATION" -> DialogType.confirmation(
                    actions.isEmpty() ? exit : actions.get(actions.size() - 1), exit);
            default -> DialogType.multiAction(actions, exit, settings.columns());
        };
    }

    private ActionButton backButton(UISession session, int width) {
        return button(
                Component.text("Voltar", NamedTextColor.RED),
                Component.text("Retorna ao painel principal", NamedTextColor.GRAY),
                audience -> {
                    if (session.isOpen()) {
                        session.context().action(UIInputAction.BACK);
                    }
                }, width);
    }

    private ActionButton inputConfirmButton(UISession session, int width) {
        return ActionButton.builder(Component.text("Confirmar", NamedTextColor.GREEN))
                .tooltip(Component.text("Valida e aplica todos os atributos", NamedTextColor.GRAY))
                .width(width)
                .action(DialogAction.customClick((view, audience) -> applyAttributeInputs(session, view), CALLBACK_OPTIONS))
                .build();
    }

    private ActionButton confirmButton(UISession session, int width) {
        return button(
                Component.text("Confirmar", NamedTextColor.GREEN),
                Component.text("Confirma a opção selecionada", NamedTextColor.GRAY),
                audience -> {
                    if (session.isOpen()) {
                        session.context().action(UIInputAction.CONFIRM);
                    }
                }, width);
    }

    private void applyAttributeInputs(UISession session, DialogResponseView view) {
        if (!session.isOpen()) return;
        Map<String, Integer> values = new java.util.LinkedHashMap<>();
        for (UIOption option : session.context().options()) {
            String id = option.id().substring("attribute:".length());
            Float value = view.getFloat(id);
            if (value == null || !Float.isFinite(value)) return;
            values.put(id, Math.round(value));
        }
        session.context().value("dialog-attribute-values", values);
        session.context().action(UIInputAction.CONFIRM);
    }

    private ActionButton attributeButton(
            UISession session,
            UIOption option,
            String label,
            String tooltip,
            UIInputAction action,
            int adjustment,
            int width
    ) {
        return button(Component.text(label, action == UIInputAction.INCREASE
                        ? NamedTextColor.GREEN : NamedTextColor.RED),
                Component.text(tooltip, NamedTextColor.GRAY),
                audience -> invoke(session, option, action, adjustment), width);
    }

    private void invoke(UISession session, UIOption option, UIInputAction action, int adjustment) {
        if (!session.isOpen()) return;
        session.context().value("selected-option", option.id());
        session.context().value("attribute-adjustment", adjustment);
        session.context().action(action);
    }

    private int remainingPoints(UISession session) {
        Object value = session.context().value("remaining-points");
        return value instanceof Number number ? number.intValue() : 0;
    }

    private String optionLimit(UISession session, String id) {
        Object limits = session.context().value("attribute-limits");
        if (limits instanceof Map<?, ?> map && map.get(id) instanceof Number number) {
            return String.valueOf(number.intValue());
        }
        return "sem limite";
    }

    private int optionLimitValue(UISession session, String id) {
        Object limits = session.context().value("attribute-limits");
        if (limits instanceof Map<?, ?> map && map.get(id) instanceof Number number) {
            return Math.max(1, number.intValue());
        }
        Object points = session.context().value("attribute-points");
        return points instanceof Number number ? Math.max(1, number.intValue()) : 1;
    }

    private String progressBar(int value, int maximum) {
        int length = 12;
        int filled = Math.min(length, (int) Math.round((double) value / maximum * length));
        return "[" + "■".repeat(filled) + "·".repeat(length - filled) + "]";
    }

    private String attributeCanvas(
            UIStageConfig.DialogSettings settings,
            String id,
            int value,
            String limit,
            int remaining,
            String progress
    ) {
        return switch (settings.canvas()) {
            case "ATTRIBUTE_SLIDE" -> "◆ " + pretty(id) + " ◆\n\n"
                    + "Valor: " + value + "\n"
                    + "Limite: " + limit + "\n"
                    + progress + "\n"
                    + "Pontos restantes: " + remaining;
            case "COMPACT" -> pretty(id) + ": " + value + "\n" + progress;
            default -> "Ajuste o atributo selecionado.\n\n"
                    + "Valor: " + value + "\n"
                    + "Limite: " + limit + "\n"
                    + progress + "\n"
                    + "Pontos restantes: " + remaining;
        };
    }

    private ActionButton optionButton(UISession session, UIOption option, String selected, int width) {
        boolean isSelected = option.id().equals(selected);
        Component label = Component.text(
                (isSelected ? "✓ " : "") + pretty(option.text()),
                isSelected ? NamedTextColor.GREEN : NamedTextColor.WHITE);
        Component tooltip = Component.text(
                option.description() == null ? "Selecionar raça" : option.description(),
                NamedTextColor.GRAY);
        return button(label, tooltip, audience -> {
            if (!session.isOpen()) return;
            // Selecting an option must not confirm the creation stage. The
            // player can review the selected race in this same dialog and
            // confirm it with Space when ready.
            session.selectOption(option.id());
            session.context().value("selected-option", option.id());
            session.context().action(UIInputAction.SELECT);
        }, width);
    }

    private ActionButton button(
            Component label,
            Component tooltip,
            java.util.function.Consumer<net.kyori.adventure.audience.Audience> callback
    ) {
        return button(label, tooltip, callback, 150);
    }

    private ActionButton button(
            Component label,
            Component tooltip,
            java.util.function.Consumer<net.kyori.adventure.audience.Audience> callback,
            int width
    ) {
        return ActionButton.builder(label)
                .tooltip(tooltip)
                .width(width)
                .action(DialogAction.customClick((view, audience) -> callback.accept(audience), CALLBACK_OPTIONS))
                .build();
    }

    private String pretty(String value) {
        if (value == null || value.isBlank() || "null".equals(value)) {
            return "Não definido";
        }
        String label = value.replace('_', ' ').replace('-', ' ');
        return Character.toUpperCase(label.charAt(0)) + label.substring(1);
    }
}
