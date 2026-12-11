package name.abuchen.portfolio.ui.dialogs;

import static name.abuchen.portfolio.util.CollectorsUtil.toMutableList;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.util.LocalSelectionTransfer;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnViewerToolTipSupport;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.ViewerDropAdapter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DragSourceAdapter;
import org.eclipse.swt.dnd.DragSourceEvent;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.dnd.TransferData;
import org.eclipse.swt.events.KeyListener;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;

import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.ui.Images;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.editor.ReportingPeriods;
import name.abuchen.portfolio.ui.editor.ReportingPeriodNotes;
import name.abuchen.portfolio.ui.util.ContextMenu;
import name.abuchen.portfolio.ui.util.SimpleAction;
import name.abuchen.portfolio.ui.util.viewers.CopyPasteSupport;
import name.abuchen.portfolio.ui.util.viewers.SafeTableColumnLayout;
import name.abuchen.portfolio.util.TextUtil;

public class EditReportingPeriodsDialog extends Dialog
{
    private TableViewer tableViewer;
    private List<ReportingPeriod> periods;

    private final Map<ReportingPeriod, String> notes = new HashMap<>();

    public EditReportingPeriodsDialog(Shell parentShell, ReportingPeriods source)
    {
        super(parentShell);
        periods = source.stream().collect(toMutableList());
        periods.forEach(period -> notes.put(period, source.getNote(period)));
    }

    public Map<ReportingPeriod, String> getNotes()
    {
        return Map.copyOf(notes);
    }

    public List<ReportingPeriod> getReportingPeriods()
    {
        return this.periods;
    }

    @Override
    protected void configureShell(Shell shell)
    {
        super.configureShell(shell);
        shell.setText(Messages.LabelReportInterval);
    }

    @Override
    protected Control createDialogArea(Composite parent)
    {
        Composite container = (Composite) super.createDialogArea(parent);

        Composite tableArea = new Composite(container, SWT.NONE);
        GridDataFactory.fillDefaults().grab(true, true).hint(SWT.DEFAULT, 300).applyTo(tableArea);
        TableColumnLayout layout = new SafeTableColumnLayout();
        tableArea.setLayout(layout);

        tableViewer = new TableViewer(tableArea, SWT.BORDER | SWT.MULTI);
        CopyPasteSupport.enableFor(tableViewer);

        final Table table = tableViewer.getTable();
        table.setHeaderVisible(false);
        table.setLinesVisible(false);

        TableViewerColumn column = new TableViewerColumn(tableViewer, SWT.None);
        layout.setColumnData(column.getColumn(), new ColumnWeightData(100));

        ColumnViewerToolTipSupport.enableFor(tableViewer);
        column.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return TextUtil.limit(getToolTipText(element), 100);
            }

            @Override
            public String getToolTipText(Object element)
            {
                var period = (ReportingPeriod) element;
                return ReportingPeriodNotes.format(period, notes.get(period));
            }

            @Override
            public Image getImage(Object element)
            {
                return Images.TEXT.image();
            }
        });
        tableViewer.setContentProvider(ArrayContentProvider.getInstance());
        tableViewer.setInput(periods);

        tableViewer.getTable().addKeyListener(KeyListener.keyReleasedAdapter(e -> {
            if (e.character == SWT.BS || e.character == SWT.DEL)
                deleteSelectedItems();
        }));

        setupDnD();

        table.addListener(SWT.MenuDetect, event -> {
            if (event.detail == SWT.MENU_MOUSE)
            {
                TableItem item = table.getItem(table.toControl(event.x, event.y));
                if (item == null)
                    event.doit = false;
                else
                    tableViewer.setSelection(new StructuredSelection(item.getData()));
            }
        });
        new ContextMenu(table, this::fillContextMenu).hook();

        Label info = new Label(container, SWT.NONE);
        info.setText(TextUtil.tooltip(Messages.LabelReportingPeriodEditTooltip));

        return container;
    }

    private void setupDnD()
    {
        Transfer[] types = new Transfer[] { LocalSelectionTransfer.getTransfer() };
        tableViewer.addDragSupport(DND.DROP_MOVE, types, new DragSourceAdapter()
        {
            @Override
            public void dragSetData(DragSourceEvent event)
            {
                IStructuredSelection selection = (IStructuredSelection) tableViewer.getSelection();
                event.doit = (selection.size() < tableViewer.getTable().getItemCount());

                if (event.doit)
                {
                    LocalSelectionTransfer.getTransfer().setSelection(selection);
                    LocalSelectionTransfer.getTransfer().setSelectionSetTime(event.time & 0xFFFFFFFFL);
                }
            }
        });

        tableViewer.addDropSupport(DND.DROP_MOVE, types, new ViewerDropAdapter(tableViewer)
        {
            @Override
            public boolean validateDrop(Object target, int operation, TransferData transferType)
            {
                return true;
            }

            @Override
            public boolean performDrop(Object data)
            {
                IStructuredSelection selection = (IStructuredSelection) data;

                List<ReportingPeriod> movedItems = new ArrayList<>();
                for (Object o : selection.toList())
                    movedItems.add((ReportingPeriod) o);

                periods.removeAll(movedItems);

                Object destination = getCurrentTarget();
                int index = periods.indexOf(destination);
                if (index >= 0)
                {

                    int location = getCurrentLocation();
                    if (location == ViewerDropAdapter.LOCATION_ON || location == ViewerDropAdapter.LOCATION_AFTER)
                        index++;

                    periods.addAll(index, movedItems);
                }
                else
                {
                    periods.addAll(movedItems);
                }

                tableViewer.refresh();

                return true;
            }
        });
    }

    private void fillContextMenu(IMenuManager manager)
    {
        var selection = tableViewer.getStructuredSelection();
        if (selection.getFirstElement() instanceof ReportingPeriod period)
        {
            manager.add(new SimpleAction(Messages.MenuReportingPeriodEditNote, a -> editNote(period)));
            manager.add(new Separator());
            manager.add(new SimpleAction(Messages.MenuReportingPeriodDelete, a -> deleteSelectedItems()));
        }
    }

    private void editNote(ReportingPeriod period)
    {
        var dialog = new InputDialog(getShell(), Messages.MenuReportingPeriodEditNote, period.toString(),
                        notes.getOrDefault(period, ""), null); //$NON-NLS-1$
        if (dialog.open() == OK)
        {
            notes.put(period, ReportingPeriodNotes.normalize(dialog.getValue()));
            tableViewer.update(period, null);
        }
    }

    private void deleteSelectedItems()
    {
        IStructuredSelection selection = (IStructuredSelection) tableViewer.getSelection();

        for (Object o : selection.toArray())
        {
            periods.remove(o);
            notes.remove(o);
        }

        tableViewer.refresh();
    }
}
