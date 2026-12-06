/*
 * This file is part of packetevents - https://github.com/retrooper/packetevents
 * Copyright (C) 2024 retrooper and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.kyori.adventure.text.serializer.gson;

import net.kyori.adventure.text.BuildableComponent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentBuilder;

import java.lang.reflect.Method;

/**
 * Minimal ABI bridge allowing a single JAR compiled against Adventure 4.26
 * to run on both Paper 1.21.11 (Adventure 4.25+) and Paper 26.1+ (Adventure 5.0+).
 */
public final class BackwardCompatUtil {

    public static final boolean IS_4_26_0_OR_NEWER;
    private static final Method COMPONENT_BUILDER_BUILD;

    static {
        boolean is4_26_0OrNewer = false;
        try {
            Component.text(42).toBuilder();
            is4_26_0OrNewer = true;
        } catch (Throwable ignored) {
        }
        IS_4_26_0_OR_NEWER = is4_26_0OrNewer;

        try {
            COMPONENT_BUILDER_BUILD = ComponentBuilder.class.getMethod("build");
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException(exception);
        }
    }

    private BackwardCompatUtil() {
    }

    public static ComponentBuilder<?, ?> toBuilder(Component component) {
        if (IS_4_26_0_OR_NEWER) {
            return component.toBuilder();
        }
        return ((BuildableComponent<?, ?>) component).toBuilder();
    }

    public static Component build(ComponentBuilder<?, ?> builder) {
        try {
            return (Component) COMPONENT_BUILDER_BUILD.invoke(builder);
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException(exception);
        }
    }
}
