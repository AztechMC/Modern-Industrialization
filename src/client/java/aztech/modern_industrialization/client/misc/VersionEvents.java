/*
 * MIT License
 *
 * Copyright (c) 2020 Azercoco & Technici4n
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package aztech.modern_industrialization.client.misc;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIText;
import aztech.modern_industrialization.config.MIClientConfig;
import java.net.URISyntaxException;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.VersionChecker;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

public class VersionEvents {
    private static void showVersionCheckInChat(ModContainer modContainer, Player player) {
        if (!FMLConfig.getBoolConfigValue(FMLConfig.ConfigValue.VERSION_CHECK) ||
                !MIClientConfig.INSTANCE.newVersionMessage.getAsBoolean()) {
            return;
        }

        var modUrlOptional = modContainer.getModInfo().getModURL();
        if (modUrlOptional.isEmpty()) {
            return;
        }

        var result = VersionChecker.getResult(modContainer.getModInfo());
        if (result.target() == null) {
            return;
        }
        if (result.status() != VersionChecker.Status.OUTDATED &&
                result.status() != VersionChecker.Status.BETA_OUTDATED) {
            return;
        }

        try {
            var targetVersion = result.target().toString();
            var modUrl = modUrlOptional.get().toString();
            Style styleClick = Style.EMPTY.withClickEvent(new ClickEvent.OpenUrl(Util.parseAndValidateUntrustedUri(modUrl)))
                    .applyFormat(ChatFormatting.UNDERLINE)
                    .applyFormat(ChatFormatting.GREEN)
                    .withHoverEvent(new HoverEvent.ShowText(MIText.ClickUrl.text()));
            player.sendSystemMessage(MIText.NewVersion.text(targetVersion,
                    MIText.CurseForge.text().setStyle(styleClick)));
        } catch (URISyntaxException ex) {
            MI.LOGGER.error("Failed to parse and validate mod url", ex);
        }
    }

    public static void init(ModContainer modContainer) {
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> {
            showVersionCheckInChat(modContainer, event.getPlayer());
        });
    }
}
