/*
 * This file is part of adventure, licensed under the MIT License.
 *
 * Copyright (c) 2017-2025 KyoriPowered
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
package net.kyori.adventure.text.serializer.legacy;

import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import net.kyori.adventure.builder.AbstractBuilder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.flattener.ComponentFlattener;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.serializer.ComponentSerializer;
import net.kyori.adventure.util.PlatformAPI;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface LegacyComponentSerializer extends ComponentSerializer<Component, TextComponent, String> {

  char SECTION_CHAR = '§';
  char AMPERSAND_CHAR = '&';
  char HEX_CHAR = '#';

  static @NotNull LegacyComponentSerializer legacySection() {
    return LegacyComponentSerializerImpl.Instances.SECTION;
  }

  static @NotNull LegacyComponentSerializer legacyAmpersand() {
    return LegacyComponentSerializerImpl.Instances.AMPERSAND;
  }

  static @NotNull LegacyComponentSerializer legacy(final char legacyCharacter) {
    if (legacyCharacter == SECTION_CHAR) {
      return legacySection();
    } else if (legacyCharacter == AMPERSAND_CHAR) {
      return legacyAmpersand();
    }
    return builder().character(legacyCharacter).build();
  }

  static @Nullable LegacyFormat parseChar(final char character) {
    return LegacyComponentSerializerImpl.legacyFormat(character);
  }

  static @NotNull Builder builder() {
    return new LegacyComponentSerializerImpl.BuilderImpl();
  }

  @Override
  @NotNull TextComponent deserialize(final @NotNull String input);

  @Override
  @NotNull String serialize(final @NotNull Component component);

  @NotNull Builder toBuilder();

  interface Builder extends AbstractBuilder<LegacyComponentSerializer> {

    @NotNull Builder character(final char legacyCharacter);

    @NotNull Builder hexCharacter(final char legacyHexCharacter);

    @NotNull Builder extractUrls();

    @NotNull Builder extractUrls(final @NotNull Pattern pattern);

    @NotNull Builder extractUrls(final @Nullable Style style);

    @NotNull Builder extractUrls(final @NotNull Pattern pattern, final @Nullable Style style);

    @NotNull Builder hexColors();

    @NotNull Builder useUnusualXRepeatedCharacterHexFormat();

    @NotNull Builder flattener(final @NotNull ComponentFlattener flattener);

    @NotNull Builder formats(final @NotNull List<CharacterAndFormat> formats);

    @Override
    @NotNull LegacyComponentSerializer build();
  }

  @PlatformAPI
  @ApiStatus.Internal
  interface Provider {

    @PlatformAPI
    @ApiStatus.Internal
    @NotNull LegacyComponentSerializer legacyAmpersand();

    @PlatformAPI
    @ApiStatus.Internal
    @NotNull LegacyComponentSerializer legacySection();

    @PlatformAPI
    @ApiStatus.Internal
    @NotNull Consumer<Builder> legacy();
  }
}
