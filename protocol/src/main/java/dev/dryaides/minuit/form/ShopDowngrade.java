package dev.dryaides.minuit.form;

import dev.dryaides.minuit.wire.Fields;
import dev.dryaides.minuit.wire.ScreenMessage;
import dev.dryaides.minuit.wire.WireNode;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Shop nodes rewritten for a client that speaks {@code form/1} without {@code form.shop}. A product
 * card becomes a row {@code fb.<id>} carrying its visible flag, holding its fallback text and a
 * button with the product's id and enabled flag, so a press reaches the session as a press on the
 * product; a cart line (a product with a quantity) becomes its fallback text. Patches to a product
 * keep only the flags and the tooltip, its visible flag going to the row: its kind-specific fields
 * mean other things on a button. The button label is a key with its English fallback, which a 1.x
 * client shows when its lang files lack the key.
 */
final class ShopDowngrade {

    /** Prefix of the row id; product ids leave room for it ({@link Shop#MAX_PRODUCT_ID}). */
    static final String ROW = "fb.";

    private ShopDowngrade() {
    }

    /** The message as such a client should get it; {@code kind} gives the kind of a node id. */
    static byte[] message(byte[] bytes, Function<String, String> kind) {
        ScreenMessage message = ScreenMessage.decode(bytes);
        if (message instanceof ScreenMessage.Open open) {
            return new ScreenMessage.Open(open.session(), open.screenId(), open.kind(), open.title(), open.size(),
                    node(open.root())).encode();
        }
        if (message instanceof ScreenMessage.Patch patch) {
            List<ScreenMessage.FieldSet> sets = new ArrayList<>();
            for (ScreenMessage.FieldSet set : patch.sets()) {
                if (set.tag() == Fields.CHILDREN) {
                    sets.add(new ScreenMessage.FieldSet(set.nodeId(), set.tag(),
                            WireNode.encodeChildren(WireNode.decodeChildren(set.value()).stream().map(ShopDowngrade::node).toList())));
                } else if (!"product".equals(kind.apply(set.nodeId()))) {
                    sets.add(set);
                } else if (set.tag() == Fields.VISIBLE && !set.nodeId().startsWith(Shop.LINE)) {
                    sets.add(new ScreenMessage.FieldSet(ROW + set.nodeId(), set.tag(), set.value()));
                } else if (kept(set.tag())) {
                    sets.add(set);
                }
            }
            return new ScreenMessage.Patch(patch.session(), patch.ack(), sets).encode();
        }
        return bytes;
    }

    static WireNode node(WireNode node) {
        if (!node.kind().equals("product")) {
            List<WireNode> kids = node.children().stream().map(ShopDowngrade::node).toList();
            return new WireNode(node.kind(), node.id(), node.fields(), kids);
        }
        Text name = node.fallback().orElse(Text.lit(""));
        WireNode text = WireNode.of("text", "", new WireNode.Field(Fields.LABEL, Fields.text(name)));
        if (node.field(Fields.QUANTITY).isPresent()) {
            return text;
        }
        List<WireNode.Field> flags = new ArrayList<>();
        List<WireNode.Field> row = new ArrayList<>();
        flags.add(new WireNode.Field(Fields.LABEL, Fields.text(Text.tr("minuit.shop.buy", "Buy"))));
        for (WireNode.Field f : node.fields()) {
            if (f.tag() == Fields.VISIBLE) {
                row.add(f);
            } else if (kept(f.tag())) {
                flags.add(f);
            }
        }
        WireNode button = new WireNode("button", node.id(), flags, List.of());
        return new WireNode("row", ROW + node.id(), row, List.of(text, button));
    }

    private static boolean kept(int tag) {
        return tag == Fields.VISIBLE || tag == Fields.ENABLED || tag == Fields.TOOLTIP;
    }
}
