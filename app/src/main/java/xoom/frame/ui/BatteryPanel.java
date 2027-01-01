package xoom.frame.ui;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import xoom.frame.core.BatteryRecord;
import xoom.frame.core.BatteryReport;

/** The averages and the last records of the battery. They scroll if they don't fit, and don't change while it is open. */
class BatteryPanel extends ScrollView {
    private static final int TITLE_SIZE_SP = 22;
    private static final int TEXT_SIZE_SP = 16;
    private static final int GAP_DP = 8;

    private final int gap = Math.round(GAP_DP * getResources().getDisplayMetrics().density);
    private final LinearLayout lines;

    /** The records go in the order they were saved. */
    BatteryPanel(Context context, List<BatteryRecord> records) {
        super(context);
        lines = new LinearLayout(context);
        lines.setOrientation(LinearLayout.VERTICAL);
        addView(lines);

        addLine("Batería", TITLE_SIZE_SP, 0);
        for (String average : BatteryReport.averages(records)) {
            addLine(average, TEXT_SIZE_SP, gap);
        }
        int top = 2 * gap;
        for (String record : BatteryReport.latest(records)) {
            addLine(record, TEXT_SIZE_SP, top);
            top = gap;
        }
    }

    private void addLine(String text, int sizeSp, int top) {
        TextView line = new TextView(getContext());
        line.setText(text);
        line.setTextSize(sizeSp);
        line.setPadding(0, top, 0, 0);
        lines.addView(line);
    }
}
