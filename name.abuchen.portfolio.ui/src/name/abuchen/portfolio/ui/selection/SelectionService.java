package name.abuchen.portfolio.ui.selection;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Collectors;

import jakarta.inject.Singleton;

import org.eclipse.e4.core.di.annotations.Creatable;

import name.abuchen.portfolio.model.Adaptor;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Security;

@Creatable
@Singleton
public class SelectionService
{
    private SecuritySelection selection;
    private final Map<Client, Set<String>> rememberedSelections = new WeakHashMap<>();

    public void rememberSelection(SecuritySelection selected)
    {
        if (!selected.isEmpty())
        {
            rememberedSelections.put(selected.getClient(),
                            selected.getSecurities().stream().map(Security::getUUID).collect(Collectors.toUnmodifiableSet()));
        }
    }

    public void rememberSelection(Client client, Object element)
    {
        var security = Adaptor.adapt(Security.class, element);
        if (security != null)
            rememberSelection(new SecuritySelection(client, security));
    }

    public Set<String> getRememberedSecurityIds(Client client)
    {
        return rememberedSelections.getOrDefault(client, Set.of());
    }

    public Optional<SecuritySelection> getSelection(Client client)
    {
        if (selection == null || client == null || !client.equals(selection.getClient()))
            return Optional.empty();

        return Optional.of(selection);
    }

    public void setSelection(SecuritySelection selection)
    {
        this.selection = selection;
    }
}
