package community.masterforge.guide;

import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class BookItem extends Item {
    private final Identifier book;

    public BookItem(Properties properties, Identifier book) {
        super(properties.stacksTo(1));
        this.book = book;
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if(level.isClientSide()) BookDefinition.open(book);
        return InteractionResult.SUCCESS;
    }
}
