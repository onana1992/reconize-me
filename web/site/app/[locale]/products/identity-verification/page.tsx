import type { Metadata } from "next";
import { HomeClose } from "../../../../components/home-close";
import { IdentityChecks } from "../../../../components/identity-checks";
import { IdentityHero } from "../../../../components/identity-hero";
import { IdentityJourney } from "../../../../components/identity-journey";
import { ProductPage } from "../../../../components/product-page";
import { getMessages } from "../../../../lib/messages";
import { pageMetadata } from "../../../../lib/metadata";
import { resolveLocale, type LocaleParams } from "../../../../lib/params";

export async function generateMetadata({ params }: LocaleParams): Promise<Metadata> {
  const locale = await resolveLocale(params);
  const copy = getMessages(locale).idv;
  return pageMetadata(locale, "identityVerification", copy.metaTitle, copy.metaDescription);
}

export default async function IdentityVerificationPage({ params }: LocaleParams) {
  const locale = await resolveLocale(params);
  const messages = getMessages(locale);
  /* `steps` a sa propre forme ici : c'est `IdentityJourney` qui le lit. */
  const { steps: _steps, ...copy } = messages.idv;
  return (
    <ProductPage
      locale={locale}
      name={messages.products.idv.name}
      copy={copy}
      hero={<IdentityHero locale={locale} />}
      journey={<IdentityJourney locale={locale} />}
      inspection={<IdentityChecks locale={locale} />}
      close={<HomeClose locale={locale} copy={messages.home} className="rm-product-close" />}
    />
  );
}
