import { EventDetailView } from './EventDetailView';

export default async function Page({ params }: { params: Promise<{ eventId: string }> }) {
  const { eventId } = await params;
  return <EventDetailView eventId={eventId} />;
}
