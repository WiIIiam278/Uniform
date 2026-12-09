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
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.Collection;
import java.util.concurrent.CompletableFuture;

// 26.4 converts the command tree into a serializable SuggestionBox, which only accepts vanilla argument types
// and suggestion providers. Wrap the ones it rejects, such as Uniform's. See CommandBoxMixin for requirements.
@SuppressWarnings({"unchecked", "rawtypes"})
@Mixin(targets = "net.minecraft.commands.SuggestionBox$SuggestionNodeConverter")
public class CommandManagerMixin {

    @WrapMethod(method = "convert(Lcom/mojang/brigadier/arguments/ArgumentType;)Lcom/mojang/brigadier/arguments/ArgumentType;")
    private ArgumentType<?> uniform$convertArgument(ArgumentType<?> type, Operation<ArgumentType<?>> original) {
        try {
            return original.call(type);
        } catch (UnsupportedOperationException e) {
            return original.call(new UniformArgument<>(type));
        }
    }

    @WrapMethod(method = "convert(Lcom/mojang/brigadier/suggestion/SuggestionProvider;)Lcom/mojang/brigadier/suggestion/SuggestionProvider;")
    private SuggestionProvider<SuggestionContext> uniform$convertSuggestions(SuggestionProvider<CommandSourceStack> provider,
                                                                             Operation<SuggestionProvider<SuggestionContext>> original) {
        try {
            return original.call(provider);
        } catch (UnsupportedOperationException e) {
            return original.call(SuggestionProviders.serverOnly((server, context, builder) -> provider.getSuggestions(
                    ((CommandContext) context).copyFor(uniform$getSource(server, context.getSource())), builder
            )));
        }
    }

    @Unique
    private static CommandSourceStack uniform$getSource(MinecraftServer server, SuggestionContext context) {
        final Entity entity = context.entity();
        return entity instanceof ServerPlayer player ? player.createCommandSourceStack() : server.createCommandSourceStack();
    }

    // Parses with the custom type on the server, and tells clients it's a quoted string, as earlier versions did
    @Unique
    private record UniformArgument<T>(ArgumentType<T> type) implements SerializableArgument.BrigadierWrapper<T> {

        @Override
        public SerializableArgument<T> argument() {
            return (SerializableArgument<T>) (SerializableArgument<?>) StringArgument.Quoted.INSTANCE;
        }

        @Override
        public T parse(StringReader reader) throws CommandSyntaxException {
            return type.parse(reader);
        }

        @Override
        public <S> T parse(StringReader reader, S source) throws CommandSyntaxException {
            return type.parse(reader, source);
        }

        @Override
        public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
            return type.listSuggestions(context, builder);
        }

        @Override
        public Collection<String> getExamples() {
            return type.getExamples();
        }

    }

}
