package dev.ksfab.core.mutations;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class MutationCommands {
    private static final SimpleCommandExceptionType WRONG_ENTITY =
            new SimpleCommandExceptionType(Component.literal("Select a standard zombie."));

    private MutationCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ksfab")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("mutation")
                        .then(Commands.literal("inspect")
                                .then(Commands.argument("entity", EntityArgument.entity())
                                        .executes(context -> inspect(context.getSource(),
                                                requireZombie(EntityArgument.getEntity(context, "entity"))))))
                        .then(Commands.literal("assign")
                                .then(assignment("aeronautical_engineer", "Aeronautical Engineer", AeronauticalEngineer::assign))
                                .then(assignment("demolitionist", "Demolitionist", Demolitionist::assign))
                                .then(assignment("combined", "Aeronautical Engineer and Demolitionist", zombie -> {
                                    AeronauticalEngineer.assign(zombie);
                                    Demolitionist.assign(zombie);
                                })))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> assignment(String id, String label, Consumer<Zombie> apply) {
        return Commands.literal(id).then(Commands.argument("entity", EntityArgument.entity()).executes(context -> {
            apply.accept(requireZombie(EntityArgument.getEntity(context, "entity")));
            context.getSource().sendSuccess(() -> Component.literal("Assigned " + label + "."), true);
            return 1;
        }));
    }

    private static int inspect(CommandSourceStack source, Zombie zombie) {
        var mutations = new ArrayList<String>();
        if (AeronauticalEngineer.hasMutation(zombie)) {
            mutations.add("Aeronautical Engineer");
        }
        if (Demolitionist.hasMutation(zombie)) {
            mutations.add("Demolitionist");
        }
        String result = mutations.isEmpty() ? "No KSFAB mutations" : "Mutation: " + String.join(", ", mutations);
        source.sendSuccess(() -> Component.literal(result), false);
        return mutations.size();
    }

    private static Zombie requireZombie(Entity entity) throws CommandSyntaxException {
        if (entity instanceof Zombie zombie && zombie.getType() == EntityType.ZOMBIE) {
            return zombie;
        }
        throw WRONG_ENTITY.create();
    }
}
