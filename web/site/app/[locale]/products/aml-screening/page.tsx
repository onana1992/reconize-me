import type { Metadata } from "next";
import { ProductPage } from "../../../../components/product-page";
import { getMessages } from "../../../../lib/messages";
import { pageMetadata } from "../../../../lib/metadata";
import { resolveLocale, type LocaleParams } from "../../../../lib/params";
import photo from "../../../../public/media/hero-signal.png";

export async function generateMetadata({ params }: LocaleParams): Promise<Metadata> {
  const locale = await resolveLocale(params);
  const copy = getMessages(locale).aml;
  return pageMetadata(locale, "amlScreening", copy.metaTitle, copy.metaDescription);
}

export default async function AmlScreeningPage({ params }: LocaleParams) {
  const locale = await resolveLocale(params);
  const messages = getMessages(locale);
  return <ProductPage locale={locale} name={messages.products.aml.name} copy={messages.aml} photo={photo} />;
}
