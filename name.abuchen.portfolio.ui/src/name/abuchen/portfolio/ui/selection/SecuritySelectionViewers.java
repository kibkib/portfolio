package name.abuchen.portfolio.ui.selection;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.eclipse.jface.viewers.IStructuredContentProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.TabFolder;

import name.abuchen.portfolio.model.Adaptor;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Security;

public final class SecuritySelectionViewers
{
    private SecuritySelectionViewers()
    {
    }

    public static TableViewer createTable(Composite parent, int style, Client client, SelectionService service)
    {
        return createTable(parent, style, client, service, true);
    }

    public static TableViewer createTable(Composite parent, int style, Client client, SelectionService service,
                    boolean restoreRememberedSelection)
    {
        return new TableViewer(parent, style)
        {
            private final Binding binding = new Binding(this, client, service,
                            () -> Arrays.stream(getSortedChildren(getInput())), restoreRememberedSelection);

            @Override
            protected void internalRefresh(Object element, boolean updateLabels)
            {
                super.internalRefresh(element, updateLabels);
                if (element == null || equals(element, getInput()))
                    binding.restoreAfterRefresh();
            }

            @Override
            @SuppressWarnings("rawtypes")
            protected void setSelectionToWidget(List selection, boolean reveal)
            {
                if ((style & SWT.VIRTUAL) == 0 || !(getContentProvider() instanceof IStructuredContentProvider)
                                || selection == null || selection.isEmpty() || getInput() == null)
                {
                    super.setSelectionToWidget(selection, reveal);
                    return;
                }

                // Virtual items can still be associated with their old rows
                // after filtering. Resolve indices against the current rows.
                var requested = new HashSet<>();
                for (Object row : selection)
                    requested.add(row);
                Object[] rows = getSortedChildren(getInput());
                int[] indices = IntStream.range(0, rows.length).filter(i -> requested.contains(rows[i])).toArray();
                if (reveal)
                {
                    getTable().setSelection(indices);
                }
                else
                {
                    getTable().deselectAll();
                    getTable().select(indices);
                }
            }
        };
    }

    public static TreeViewer createTree(Composite parent, int style, Client client, SelectionService service)
    {
        return new TreeViewer(parent, style)
        {
            private final Binding binding = new Binding(this, client, service, () -> descendants(getInput()), true);

            private Stream<Object> descendants(Object parentElement)
            {
                var provider = (ITreeContentProvider) getContentProvider();
                return Arrays.stream(getSortedChildren(parentElement))
                                .flatMap(row -> provider.hasChildren(row)
                                                ? Stream.concat(Stream.of(row), descendants(row)) : Stream.of(row));
            }

            @Override
            protected void inputChanged(Object input, Object oldInput)
            {
                super.inputChanged(input, oldInput);
                binding.restoreAfterRefresh();
            }

            @Override
            protected void internalRefresh(Object element, boolean updateLabels)
            {
                super.internalRefresh(element, updateLabels);
                if (element == null || equals(element, getInput()))
                    binding.restoreAfterRefresh();
            }
        };
    }

    private static final class Binding
    {
        private final StructuredViewer viewer;
        private final Client client;
        private final SelectionService service;
        private final Supplier<Stream<Object>> visibleRows;
        private final boolean restoreRememberedSelection;
        private boolean restorePending;

        Binding(StructuredViewer viewer, Client client, SelectionService service, Supplier<Stream<Object>> visibleRows,
                        boolean restoreRememberedSelection)
        {
            this.viewer = viewer;
            this.client = client;
            this.service = service;
            this.visibleRows = visibleRows;
            this.restoreRememberedSelection = restoreRememberedSelection;

            Control control = viewer.getControl();
            // The SWT event denotes a user selection. Viewer refreshes can also
            // emit selection changes, including empty selections when filtered.
            control.addListener(SWT.Selection,
                            e -> service.rememberSelection(SecuritySelection.from(client, viewer.getStructuredSelection())));
            if (!restoreRememberedSelection)
                return;

            control.addListener(SWT.Show, e -> restoreAfterRefresh());
            control.addListener(SWT.FocusIn, e -> restoreAfterRefresh());

            for (Composite parent = control.getParent(); parent != null; parent = parent.getParent())
            {
                if (parent instanceof CTabFolder || parent instanceof TabFolder)
                {
                    Composite folder = parent;
                    Listener listener = e -> restoreAfterRefresh();
                    folder.addListener(SWT.Selection, listener);
                    control.addDisposeListener(e -> {
                        if (!folder.isDisposed())
                            folder.removeListener(SWT.Selection, listener);
                    });
                    break;
                }
            }
        }

        void restoreAfterRefresh()
        {
            if (!restoreRememberedSelection || restorePending || service.getRememberedSecurityIds(client).isEmpty())
                return;

            // Let JFace finish restoring its own selection and let the view
            // install its input and any explicit navigation selection.
            restorePending = true;
            viewer.getControl().getDisplay().asyncExec(() -> {
                restorePending = false;
                Control control = viewer.getControl();
                if (control.isDisposed() || !control.isVisible() || viewer.getInput() == null
                                || !viewer.getSelection().isEmpty())
                    return;

                var remembered = service.getRememberedSecurityIds(client);
                if (remembered.isEmpty())
                    return;

                long limit = (control.getStyle() & SWT.MULTI) != 0 ? Long.MAX_VALUE : 1;
                var matches = visibleRows.get().filter(row -> {
                    var security = Adaptor.adapt(Security.class, row);
                    return security != null && remembered.contains(security.getUUID());
                }).limit(limit).toList();
                if (!matches.isEmpty())
                    viewer.setSelection(new StructuredSelection(matches), true);
            });
        }
    }
}
