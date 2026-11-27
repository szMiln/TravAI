
package hu.travai.util;

import javafx.scene.control.Dialog;

public final class DialogUtil {

    private DialogUtil() {
    }

    public static void applyDarkTheme(Dialog<?> dialog) {

        var stylesheet = DialogUtil.class
                .getResource("/css/style.css");

        if (stylesheet != null) {

            String url = stylesheet.toExternalForm();

            if (!dialog.getDialogPane()
                    .getStylesheets().contains(url)) {

                dialog.getDialogPane()
                        .getStylesheets()
                        .add(url);
            }
        }
    }
}
