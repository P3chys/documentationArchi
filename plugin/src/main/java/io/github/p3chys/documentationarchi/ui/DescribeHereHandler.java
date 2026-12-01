package io.github.p3chys.documentationarchi.ui;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.handlers.HandlerUtil;

/**
 * The right-click "Describe Here" of elements in a view: the export describes them on this view's page, not on the
 * first that shows them ({@link HomeView}). On elements already described here it takes that back; the context menu
 * then names it "Stop Describing Here" ({@link DescribeHereMenu}).
 */
public class DescribeHereHandler extends AbstractHandler {

    @Override
    public Object execute(ExecutionEvent event) {
        run(HandlerUtil.getActiveShell(event), HomeView.Target.of(ExportHandler.selected(event)));
        return null;
    }

    static void run(Shell shell, HomeView.Target target) {
        if (target == null) {
            MessageDialog.openInformation(shell, "Describe Here",
                    "Select the elements in a view that its page should describe.");
            return;
        }
        ModelCommands.execute(target.view.getArchimateModel(), HomeView.toggle(target.view, target.elements));
    }
}
