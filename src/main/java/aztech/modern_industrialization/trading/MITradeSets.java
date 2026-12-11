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

package aztech.modern_industrialization.trading;

import aztech.modern_industrialization.MI;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.TradeSets;

public class MITradeSets {
    public static final ResourceKey<TradeSet> INDUSTRIALIST_LEVEL_1 = resourceKey("industrialist/level_1");
    public static final ResourceKey<TradeSet> INDUSTRIALIST_LEVEL_2 = resourceKey("industrialist/level_2");
    public static final ResourceKey<TradeSet> INDUSTRIALIST_LEVEL_3 = resourceKey("industrialist/level_3");
    public static final ResourceKey<TradeSet> INDUSTRIALIST_LEVEL_4 = resourceKey("industrialist/level_4");
    public static final ResourceKey<TradeSet> INDUSTRIALIST_LEVEL_5 = resourceKey("industrialist/level_5");

    public static void bootstrap(BootstrapContext<TradeSet> context) {
        TradeSets.register(context, INDUSTRIALIST_LEVEL_1, MITradeTags.INDUSTRIALIST_LEVEL_1);
        TradeSets.register(context, INDUSTRIALIST_LEVEL_2, MITradeTags.INDUSTRIALIST_LEVEL_2);
        TradeSets.register(context, INDUSTRIALIST_LEVEL_3, MITradeTags.INDUSTRIALIST_LEVEL_3);
        TradeSets.register(context, INDUSTRIALIST_LEVEL_4, MITradeTags.INDUSTRIALIST_LEVEL_4);
        TradeSets.register(context, INDUSTRIALIST_LEVEL_5, MITradeTags.INDUSTRIALIST_LEVEL_5);
    }

    private static ResourceKey<TradeSet> resourceKey(String path) {
        return ResourceKey.create(Registries.TRADE_SET, MI.id(path));
    }
}
