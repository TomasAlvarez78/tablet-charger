package xoom.frame.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.util.List;
import xoom.frame.core.FolderCount;

/** The folders to choose from, with the one in use marked. */
class FolderList extends LinearLayout {
    private static final int TEXT_SIZE_SP = 22;
    private static final int ROW_HEIGHT_DP = 64;

    private final TextView title;
    private final ListView list;
    private String chosen;

    /** Starts without folders, and runs onChosen after each touch on one of them. */
    FolderList(Context context, String chosen, Runnable onChosen) {
        super(context);
        this.chosen = chosen;
        setOrientation(VERTICAL);

        title = new TextView(context);
        title.setTextSize(TEXT_SIZE_SP);
        title.setText("Buscando carpetas…");
        addView(title);

        list = new ListView(context);
        list.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        list.setOnItemClickListener((parent, row, position, id) -> {
            this.chosen = ((FolderCount) parent.getItemAtPosition(position)).path;
            onChosen.run();
        });
        addView(list, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
    }

    /** Path of the folder that is marked, or that will be when the folders are shown. */
    String chosen() {
        return chosen;
    }

    void show(List<FolderCount> folders) {
        title.setText("Carpeta de fotos");
        list.setAdapter(new Rows(getContext(), folders));
        for (int i = 0; i < folders.size(); i++) {
            if (folders.get(i).path.equals(chosen)) {
                list.setItemChecked(i, true);
                // Brings it into sight.
                list.setSelection(i);
            }
        }
    }

    private static class Rows extends ArrayAdapter<FolderCount> {
        private final int minHeight = Math.round(ROW_HEIGHT_DP * getContext().getResources().getDisplayMetrics().density);

        Rows(Context context, List<FolderCount> folders) {
            super(context, android.R.layout.simple_list_item_single_choice, folders);
        }

        @Override
        public View getView(int position, View oldRow, ViewGroup parent) {
            TextView row = (TextView) super.getView(position, oldRow, parent);
            FolderCount folder = getItem(position);
            row.setText(folder.path + "\n" + folder.photosText());
            // The height of Android's row is fixed, and would cut a long path.
            row.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            row.setMinHeight(minHeight);
            return row;
        }
    }
}
