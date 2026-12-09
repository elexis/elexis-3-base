package at.medevit.ch.artikelstamm.ui;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.ui.handlers.HandlerUtil;

import at.medevit.ch.artikelstamm.IArtikelstammItem;
import ch.elexis.core.cdi.PortableServiceLoader;
import ch.elexis.core.common.ElexisEventTopics;
import ch.elexis.core.model.IBillable;
import ch.elexis.core.model.IBilled;
import ch.elexis.core.model.billable.DiscountBillable;
import ch.elexis.core.services.IBillingService;
import ch.elexis.core.services.IContextService;
import ch.elexis.core.services.holder.ContextServiceHolder;
import ch.rgw.tools.Money;

public class ArticleDiscountHandler extends AbstractHandler {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		Optional<IBilled> selection = ContextServiceHolder.get().getTyped(IBilled.class);
		if (selection.isPresent()) {
			IArtikelstammItem article = (IArtikelstammItem) selection.get().getBillable();
			Optional<Integer> lastDiscount = DiscountBillable.getLastAmountCents(article);

			InputDialog dlg = new InputDialog(HandlerUtil.getActiveShell(event), "Rabatt", // $NON-NLS-1$
					"Rabatt für den Artikel " + article.getLabel() + " in Rappen",
					lastDiscount.isPresent() ? lastDiscount.get().toString() : StringUtils.EMPTY, // $NON-NLS-1$
					null);
			if (dlg.open() == Dialog.OK) {
				String val = dlg.getValue().trim();
				Money discount = new Money();
				discount.addCent(val);
				DiscountBillable discountBillable = new DiscountBillable(article,
						discount.isNegative() ? discount.getCents() : discount.negate().getCents());
				IBillingService billingService = PortableServiceLoader.get(IBillingService.class);
				if (billingService != null) {
					billingService.bill(discountBillable, selection.get().getEncounter(), 1.0);
					PortableServiceLoader.ungetService(billingService);
					IContextService contextService = PortableServiceLoader.get(IContextService.class);
					if (contextService != null) {
						contextService.postEvent(ElexisEventTopics.EVENT_UPDATE, selection.get().getEncounter());
						PortableServiceLoader.ungetService(contextService);
					}
				}
				return true;
			}
		}
		return null;
	}

	@Override
	public boolean isEnabled() {
		Optional<IBilled> selection = ContextServiceHolder.get().getTyped(IBilled.class);
		if (selection.isPresent()) {
			IBillable billable = selection.get().getBillable();
			return billable instanceof IArtikelstammItem;
		}
		return false;
	}
}
