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
package net.kyori.adventure.text.serializer.gson;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.kyori.adventure.builder.AbstractBuilder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.json.JSONComponentSerializer;
import net.kyori.adventure.text.serializer.json.JSONOptions;
import net.kyori.adventure.text.serializer.json.LegacyHoverEventSerializer;
import net.kyori.adventure.util.PlatformAPI;
import net.kyori.option.OptionState;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface GsonComponentSerializer extends JSONComponentSerializer {

  static @NotNull GsonComponentSerializer gson() {
    return GsonComponentSerializerImpl.Instances.INSTANCE;
  }

  static @NotNull GsonComponentSerializer colorDownsamplingGson() {
    return GsonComponentSerializerImpl.Instances.LEGACY_INSTANCE;
  }

  static @NotNull Builder builder() {
    return new GsonComponentSerializerImpl.BuilderImpl();
  }

  @NotNull Gson serializer();

  @NotNull UnaryOperator<GsonBuilder> populator();

  @NotNull Component deserializeFromTree(final @NotNull JsonElement input);

  @NotNull JsonElement serializeToTree(final @NotNull Component component);

  @NotNull Builder toBuilder();

  interface Builder extends AbstractBuilder<GsonComponentSerializer>, JSONComponentSerializer.Builder {

    @Override
    @NotNull Builder options(final @NotNull OptionState flags);

    @Override
    @NotNull Builder editOptions(final @NotNull Consumer<OptionState.Builder> optionEditor);

    @Override
    default @NotNull Builder downsampleColors() {
      return this.editOptions(features -> features.value(JSONOptions.EMIT_RGB, false));
    }

    @Deprecated
    default @NotNull Builder legacyHoverEventSerializer(final @Nullable net.kyori.adventure.text.serializer.gson.LegacyHoverEventSerializer serializer) {
      return this.legacyHoverEventSerializer((LegacyHoverEventSerializer) serializer);
    }

    @Override
    @NotNull Builder legacyHoverEventSerializer(final @Nullable LegacyHoverEventSerializer serializer);

    @Override
    @Deprecated
    default @NotNull Builder emitLegacyHoverEvent() {
      return this.editOptions(b -> b.value(JSONOptions.EMIT_HOVER_SHOW_ENTITY_ID_AS_INT_ARRAY, false));
    }

    @Override
    @NotNull GsonComponentSerializer build();
  }

  @PlatformAPI
  @ApiStatus.Internal
  interface Provider {

    @PlatformAPI
    @ApiStatus.Internal
    @NotNull GsonComponentSerializer gson();

    @PlatformAPI
    @ApiStatus.Internal
    @NotNull GsonComponentSerializer gsonLegacy();

    @PlatformAPI
    @ApiStatus.Internal
    @NotNull Consumer<Builder> builder();
  }
}
