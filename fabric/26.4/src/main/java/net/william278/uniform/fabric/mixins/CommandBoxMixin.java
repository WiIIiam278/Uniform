/*
 * This file is part of Uniform, licensed under the GNU General Public License v3.0.
 *
 *  Copyright (c) Tofaa2
 *  Copyright (c) William278 <will27528@gmail.com>
 *  Copyright (c) contributors
 *
 *  This program is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package net.william278.uniform.fabric.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.function.Predicate;

// 26.4 copies the command tree into ParseBox and SuggestionBox, which only accept vanilla/Fabric
// permission checks as requirements. Turn any it rejects, such as Uniform's, into Fabric checks.
@SuppressWarnings({"unchecked", "rawtypes"})
@Mixin(CommandBox.class)
public class CommandBoxMixin {

    @WrapMethod(method = "convertNodePermissionCheck")
    private static Predicate<?> uniform$convertRequirement(Predicate<?> requirement, Operation<Predicate<?>> original) {
        try {
            return original.call(requirement);
        } catch (UnsupportedOperationException e) {
            final Predicate<PermissionContext> check = context -> {
                final CommandSourceStack source = uniform$getSource(context);
                return source != null && ((Predicate<CommandSourceStack>) requirement).test(source);
            };
            return original.call((Predicate) PermissionPredicates.custom(check, false));
        }
    }

    @Unique
    private static CommandSourceStack uniform$getSource(PermissionContext context) {
        final CommandSourceStack source = context.orElse(PermissionContext.COMMAND_SOURCE_STACK, null);
        if (source != null) {
            return source;
        }
        if (context.orElse(PermissionContext.ENTITY, null) instanceof ServerPlayer player) {
            return player.createCommandSourceStack();
        }
        final MinecraftServer server = context.orElse(PermissionContext.SERVER, null);
        return server != null ? server.createCommandSourceStack() : null;
    }

}
