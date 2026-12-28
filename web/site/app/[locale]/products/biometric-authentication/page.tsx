import type { Metadata } from "next";
import { BiometricHero } from "../../../../components/biometric-hero";
import { BiometricJourney } from "../../../../components/biometric-journey";
import { BiometricUses } from "../../../../components/biometric-uses";
import { HomeClose } from "../../../../components/home-close";
import { ProductPage } from "../../../../components/product-page";
import { getMessages } from "../../../../lib/messages";
import { pageMetadata } from "../../../../lib/metadata";
import { resolveLocale, type LocaleParams } from "../../../../lib/params";

export async function generateMetadata({ params }: LocaleParams): Promise<Metadata> {
  const locale = await resolveLocale(params);
  const copy = getMessages(locale).biometric;
  return pageMetadata(locale, "biometricAuthentication", copy.metaTitle, copy.metaDescription);
}

export default async function BiometricAuthenticationPage({ params }: LocaleParams) {
  const locale = await resolveLocale(params);
  const messages = getMessages(locale);
  /* `steps` a sa propre forme ici : c'est `BiometricJourney` qui le lit. */
  const { steps: _steps, ...copy } = messages.biometric;
  return (
    <ProductPage
      locale={locale}
      name={messages.products.biometric.name}
      copy={copy}
      hero={<BiometricHero locale={locale} />}
      journey={<BiometricJourney locale={locale} />}
      usesSection={<BiometricUses locale={locale} />}
      close={<HomeClose locale={locale} copy={messages.home} className="rm-product-close" />}
    />
  );
}
