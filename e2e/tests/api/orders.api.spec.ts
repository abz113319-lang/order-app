import { test, expect } from '@playwright/test';

// 202310774

test.describe('Orders API', () => {
  test('valid request returns 201 with id, status and total', async ({ request }) => {
    const res = await request.post('/api/orders', {
      data: { customerId: 'C-1', quantity: 2, unitPrice: 30 },
    });

    expect(res.status()).toBe(201);
    const body = await res.json();
    expect(body.id).toBeTruthy();
    expect(body.status).toBe('PAID');
    expect(body.total).toBeCloseTo(60, 2);
  });

  test('subtotal of exactly 100 gets no discount', async ({ request }) => {
    const res = await request.post('/api/orders', {
      data: { customerId: 'C-1', quantity: 2, unitPrice: 50 },
    });

    expect(res.status()).toBe(201);
    expect((await res.json()).total).toBeCloseTo(100, 2);
  });

  test('subtotal above 100 gets 10% discount', async ({ request }) => {
    const res = await request.post('/api/orders', {
      data: { customerId: 'C-1', quantity: 5, unitPrice: 30 },
    });

    expect(res.status()).toBe(201);
    expect((await res.json()).total).toBeCloseTo(135, 2);
  });

  test('empty customer id returns 400', async ({ request }) => {
    const res = await request.post('/api/orders', {
      data: { customerId: '', quantity: 1, unitPrice: 10 },
    });

    expect(res.status()).toBe(400);
    expect(await res.text()).toContain('Customer id');
  });

  test('quantity of zero returns 400', async ({ request }) => {
    const res = await request.post('/api/orders', {
      data: { customerId: 'C-1', quantity: 0, unitPrice: 10 },
    });

    expect(res.status()).toBe(400);
  });

  test('unknown order id returns 404', async ({ request }) => {
    const res = await request.get('/api/orders/does-not-exist');

    expect(res.status()).toBe(404);
  });

  test('created order can be read back', async ({ request }) => {
    const created = await request.post('/api/orders', {
      data: { customerId: 'C-7', quantity: 3, unitPrice: 20 },
    });
    expect(created.status()).toBe(201);
    const order = await created.json();

    const res = await request.get(`/api/orders/${order.id}`);

    expect(res.status()).toBe(200);
    const body = await res.json();
    expect(body.id).toBe(order.id);
    expect(body.customerId).toBe('C-7');
    expect(body.quantity).toBe(3);
    expect(body.total).toBeCloseTo(60, 2);
    expect(body.status).toBe('PAID');
  });
});
