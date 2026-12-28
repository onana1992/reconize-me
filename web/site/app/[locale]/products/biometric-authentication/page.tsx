import type { Metadata } from "next";
import { ProductPage } from "../../../../components/product-page";
import { getMessages } from "../../../../lib/messages";
import { pageMetadata } from "../../../../lib/metadata";
import { resolveLocale, type LocaleParams } from "../../../../lib/params";
import photo from "../../../../public/media/industry-telecom.jpg";

export async function generateMetadata({ params }: LocaleParams): Promise<Metadata> {
  const locale = await resolveLocale(params);
  const copy = getMessages(locale).biometric;
  return pageMetadata(locale, "biometricAuthentication", copy.metaTitle, copy.metaDescription);
}

export default async function BiometricAuthenticationPage({ params }: LocaleParams) {
  const locale = await resolveLocale(params);
  const messages = getMessages(locale);
  return (
    <ProductPage locale={locale} name={messages.products.biometric.name} copy={messages.biometric} photo={photo} />
  );
}
