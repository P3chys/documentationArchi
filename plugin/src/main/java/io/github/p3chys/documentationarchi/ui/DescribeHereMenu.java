package io.github.p3chys.documentationarchi.ui;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.CompoundContributionItem;

/**
 * "Describe Here" in the context menu of a view, named "Stop Describing Here" when the selected elements are all
 * described on this view already, since running it again takes that back. Built each time the menu opens, so the
 * name follows the selection.
 */
public class DescribeHereMenu extends CompoundContributionItem {

    @Override
    protected IContributionItem[] getContributionItems() {
        HomeView.Target target;
        try {
            target = HomeView.Target.of(ExportHandler.selected(
                    PlatformUI.getWorkbench().getActiveWorkbenchWindow().getSelectionService().getSelection()));
        } catch (NullPointerException e) { // no workbench window
            return new IContributionItem[0];
        }
        Action action = new Action(target == null ? "Describe Here" : target.label()) {
            @Override
            public void run() {
                DescribeHereHandler.run(Display.getCurrent().getActiveShell(), target);
            }
        };
        return new IContributionItem[] { new ActionContributionItem(action) };
    }
}
