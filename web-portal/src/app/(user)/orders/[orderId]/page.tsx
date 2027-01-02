import { OrderView } from './OrderView';

export default async function Page({ params }: { params: Promise<{ orderId: string }> }) {
  const { orderId } = await params;
  return <OrderView key={orderId} orderId={orderId} />;
}
