package com.beast.fovchanger;

import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;

import java.util.List;

import static com.beast.fovchanger.FovChangerMod.*;

public class FovCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "fovchanger";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/fovchanger [menu|sprint|speed|fly|bow|transition|reset]";
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "menu", "sprint", "speed", "fly", "bow", "transition", "reset");
        }
        if (args.length == 2) {
            String c = args[0].toLowerCase();
            if ("sprint".equals(c) || "speed".equals(c) || "fly".equals(c)
                    || "bow".equals(c) || "transition".equals(c)) {
                return getListOfStringsMatchingLastWord(args, "reset");
            }
        }
        return null;
    }

    private void sendStatus(ICommandSender sender) {
        String sprint = sprintFov > 0F ? fmt(sprintFov) : fmt(vanillaSprintFov()) + " (vanilla)";
        sender.addChatMessage(new ChatComponentText(
                "[ fovchanger ] : [ fov : " + fmt(Minecraft.getMinecraft().gameSettings.fovSetting) + " ] "
                        + "[ sprint : " + sprint + " ] "
                        + "[ speed : " + (int) speedPct + "% ] "
                        + "[ fly : " + (int) flyPct + "% ] "
                        + "[ bow : " + (int) bowPct + "% ] "
                        + "[ transition : " + (int) transitionPct + "% ]"));
    }

    // which: 0 = speed, 1 = fly, 2 = bow, 3 = transition
    private boolean setPct(ICommandSender sender, String name, String arg, int which) {
        float v;
        if ("reset".equalsIgnoreCase(arg)) {
            v = 100F;
        } else {
            try {
                float parsed = Float.parseFloat(arg.replace(',', '.'));
                v = which == 3 ? clampTransition(parsed) : clampPct(parsed);
            } catch (NumberFormatException e) {
                sender.addChatMessage(new ChatComponentText(
                        "/fovchanger " + name + (which == 3 ? " <10-200|reset>" : " <0-200|reset>")));
                return false;
            }
        }
        if (which == 0) speedPct = v;
        else if (which == 1) flyPct = v;
        else if (which == 2) bowPct = v;
        else transitionPct = v;
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            sendStatus(sender);
            return;
        }

        String cmd = args[0].toLowerCase();

        if ("menu".equals(cmd)) {
            // abre no proximo tick, porque o chat fecha a tela logo apos o comando
            openMenuRequested = true;
            return;
        } else if ("reset".equals(cmd)) {
            sprintFov = 0F;
            speedPct = 100F;
            flyPct = 100F;
            bowPct = 100F;
            transitionPct = 100F;
        } else if ("sprint".equals(cmd) && args.length > 1) {
            if ("reset".equalsIgnoreCase(args[1])) {
                sprintFov = 0F;
            } else {
                try {
                    sprintFov = clampSprint(Float.parseFloat(args[1].replace(',', '.')));
                } catch (NumberFormatException e) {
                    sender.addChatMessage(new ChatComponentText("/fovchanger sprint <30-140|reset>"));
                    return;
                }
            }
        } else if ("speed".equals(cmd) && args.length > 1) {
            if (!setPct(sender, "speed", args[1], 0)) return;
        } else if ("fly".equals(cmd) && args.length > 1) {
            if (!setPct(sender, "fly", args[1], 1)) return;
        } else if ("bow".equals(cmd) && args.length > 1) {
            if (!setPct(sender, "bow", args[1], 2)) return;
        } else if ("transition".equals(cmd) && args.length > 1) {
            if (!setPct(sender, "transition", args[1], 3)) return;
        } else {
            sendStatus(sender);
            return;
        }

        saveSettings();
        sendStatus(sender);
    }
}
