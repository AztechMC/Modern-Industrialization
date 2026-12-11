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

package aztech.modern_industrialization.client.machines.models;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

public enum OverlayName implements StringRepresentable {
    TOP,
    TOP_ACTIVE,
    SIDE,
    SIDE_ACTIVE,
    BOTTOM,
    BOTTOM_ACTIVE,
    FRONT,
    FRONT_ACTIVE,
    LEFT,
    LEFT_ACTIVE,
    RIGHT,
    RIGHT_ACTIVE,
    BACK,
    BACK_ACTIVE,
    TOP_S,
    TOP_S_ACTIVE,
    TOP_W,
    TOP_W_ACTIVE,
    TOP_N,
    TOP_N_ACTIVE,
    TOP_E,
    TOP_E_ACTIVE,
    BOTTOM_S,
    BOTTOM_S_ACTIVE,
    BOTTOM_W,
    BOTTOM_W_ACTIVE,
    BOTTOM_N,
    BOTTOM_N_ACTIVE,
    BOTTOM_E,
    BOTTOM_E_ACTIVE,
    OUTPUT,
    ITEM_AUTO,
    FLUID_AUTO;

    public static final EnumCodec<OverlayName> CODEC = StringRepresentable.fromEnum(OverlayName::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
