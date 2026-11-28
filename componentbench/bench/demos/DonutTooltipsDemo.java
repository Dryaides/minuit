package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.DonutChartComponent;

/** DonutChartComponent.tooltips: every slice, only where a name is cut, or never. */
public final class DonutTooltipsDemo implements Demo {
    private static final int W = 200;
    private static final int H = 96;

    private static DonutChartComponent ores(DonutChartComponent.Tooltips tips) {
        return new DonutChartComponent(new Box("d", 6, 6, W - 12, H - 12)).centerLabel("Blocks").tooltips(tips)
                .slice("Iron", 120, DonutChartDemo.IRON).slice("Gold", 40, DonutChartDemo.GOLD)
                .slice("Copper", 80, DonutChartDemo.COPPER).slice("Deepslate diamond ore", 12, DonutChartDemo.DIAMOND);
    }

    /** A point on a legend row, as DonutChartDemo aims: rows of 10, centred down the box, at its right. */
    private static int[] onRow(DonutChartComponent c, int row) {
        int shown = Math.min(c.rowCount(), c.h() / 10);
        return new int[] {c.x() + c.w() - Math.min(c.w() - c.h() - 6, 80) + 10, c.y() + (c.h() - shown * 10) / 2 + row * 10 + 4};
    }

    @Override
    public void states(Stage stage) {
        stage.state("when cut: whole name, no tip", W, H, s -> {
            DonutChartComponent c = s.add(ores(DonutChartComponent.Tooltips.WHEN_CUT));
            int[] at = onRow(c, 0);
            s.move(at[0], at[1]);
            s.settle(800);
        });
        stage.state("when cut: cut name shows its tip", W, H + 16, s -> {
            DonutChartComponent c = s.add(ores(DonutChartComponent.Tooltips.WHEN_CUT));
            int[] at = onRow(c, 3);
            s.move(at[0], at[1]);
            s.settle(800);
        });
        stage.state("never: cut name, no tip", W, H, s -> {
            DonutChartComponent c = s.add(ores(DonutChartComponent.Tooltips.NEVER));
            int[] at = onRow(c, 3);
            s.move(at[0], at[1]);
            s.settle(800);
        });
    }
}
