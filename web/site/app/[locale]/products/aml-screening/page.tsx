import type { Metadata } from "next";
import { AmlChecks } from "../../../../components/aml-checks";
import { AmlHero } from "../../../../components/aml-hero";
import { AmlJourney } from "../../../../components/aml-journey";
import { AmlSources } from "../../../../components/aml-sources";
import { HomeClose } from "../../../../components/home-close";
import { ProductPage } from "../../../../components/product-page";
import { getMessages } from "../../../../lib/messages";
import { pageMetadata } from "../../../../lib/metadata";
import { resolveLocale, type LocaleParams } from "../../../../lib/params";

export async function generateMetadata({ params }: LocaleParams): Promise<Metadata> {
  const locale = await resolveLocale(params);
  const copy = getMessages(locale).aml;
  return pageMetadata(locale, "amlScreening", copy.metaTitle, copy.metaDescription);
}

export default async function AmlScreeningPage({ params }: LocaleParams) {
  const locale = await resolveLocale(params);
  const messages = getMessages(locale);
  /* `steps` a sa propre forme ici : c'est `AmlJourney` qui le lit. */
  const { steps: _steps, sources: _sources, ...copy } = messages.aml;
  return (
    <ProductPage
      locale={locale}
      name={messages.products.aml.name}
      copy={copy}
      hero={<AmlHero locale={locale} />}
      journey={<AmlJourney locale={locale} />}
      inspection={<AmlChecks locale={locale} />}
      usesSection={<AmlSources locale={locale} />}
      close={<HomeClose locale={locale} copy={messages.home} className="rm-product-close" />}
    />
  );
}
