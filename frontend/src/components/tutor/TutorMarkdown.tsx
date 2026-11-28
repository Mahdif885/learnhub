import { RichText } from '../content/RichText';

/** Renders a tutor answer written in Markdown. Raw HTML in the answer is never rendered. */
export function TutorMarkdown({ text }: { text: string }) {
  return <RichText text={text} variant="chat" />;
}
