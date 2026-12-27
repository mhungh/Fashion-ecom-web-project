'use strict';
const test = require('node:test');
const assert = require('node:assert/strict');
const {orderTargets, shipmentTargets, positiveId, requestJson, canCollect, nextHint} =
  require('../../main/webapp/assets/js/order-admin.js');

test('order actions follow OrderService and payment cancellation gate', () => {
  const detail = (status, shipment, payment) => ({
    order: {status}, shipment: shipment ? {status:shipment} : null, payment: payment ? {status:payment} : null
  });
  assert.deepEqual(orderTargets(detail('PENDING',null,'PENDING')), ['CONFIRMED','CANCELLED']);
  assert.deepEqual(orderTargets(detail('CONFIRMED',null,'PENDING')), ['PROCESSING','CANCELLED']);
  assert.deepEqual(orderTargets(detail('PROCESSING','PENDING','PENDING')), ['CANCELLED']);
  assert.deepEqual(orderTargets(detail('PROCESSING','SHIPPED','PENDING')), []);
  assert.deepEqual(orderTargets(detail('PENDING',null,'PAID')), ['CONFIRMED']);
  assert.deepEqual(orderTargets(detail('SHIPPED','SHIPPED','PENDING')), []);
  assert.deepEqual(orderTargets(detail('DELIVERED','DELIVERED','PENDING')), []);
  assert.deepEqual(orderTargets(detail('CANCELLED',null,'CANCELLED')), []);
});
test('shipment transitions match ShipmentService', () => {
  assert.deepEqual(shipmentTargets('PENDING'), ['SHIPPED']);
  assert.deepEqual(shipmentTargets('SHIPPED'), ['IN_TRANSIT','DELIVERED','FAILED']);
  assert.deepEqual(shipmentTargets('IN_TRANSIT'), ['DELIVERED','FAILED']);
  assert.deepEqual(shipmentTargets('FAILED'), ['IN_TRANSIT']);
  assert.deepEqual(shipmentTargets('CANCELLED'), []);
  assert.deepEqual(shipmentTargets('DELIVERED'), []);
});
test('invalid ID is rejected prior to request', () => {
  for (const id of ['','-1','0','1e2','1.5','9007199254740993',null]) assert.throws(() => positiveId(id));
  assert.equal(positiveId('123'),123);
});
test('COD link only when order delivered and matching pending payment', () => {
  const detail = {order:{status:'DELIVERED',total:100},payment:{status:'PENDING',method:'COD',amount:100}};
  assert.ok(canCollect(detail));
  assert.ok(!canCollect({...detail,order:{...detail.order,status:'SHIPPED'}}));
  assert.ok(!canCollect({...detail,payment:{...detail.payment,status:'PAID'}}));
  assert.ok(!canCollect({...detail,payment:{...detail.payment,amount:99}}));
});
test('JSON commands call existing API with CSRF header, credentials and exact payload', async () => {
  const body = {orderId:7,target:'CONFIRMED',reason:'Xác nhận'};
  const result = await requestJson('/context/api/admin/orders','token',body,async (url,options) => {
    assert.equal(url,'/context/api/admin/orders');
    assert.equal(options.method,'POST');
    assert.equal(options.credentials,'same-origin');
    assert.equal(options.headers['X-CSRF-Token'],'token');
    assert.equal(options.headers['Content-Type'],'application/json');
    assert.deepEqual(JSON.parse(options.body),body);
    return {ok:true,status:200,json:async()=>({id:7,status:'CONFIRMED'})};
  });
  assert.deepEqual(result,{id:7,status:'CONFIRMED'});
});
test('GET is read only and reports errors; no success inferred on rejected fetch', async () => {
  await requestJson('/context/api/admin/shipments?id=7','token',undefined,async (_,options) => {
    assert.equal(options.method,undefined);
    assert.equal(options.body,undefined);
    assert.equal(options.headers['X-CSRF-Token'],undefined);
    return {ok:true,status:200,json:async()=>({id:7})};
  });
  for (const status of [401,403,404,409,500]) {
    await assert.rejects(requestJson('/context/api/admin/orders','token',{},async () =>
      ({ok:false,status,json:async()=>({error:'original'})})), err => err.status === status);
  }
  await assert.rejects(requestJson('/context/api/admin/orders','token',{},async () => {throw new Error('network');}));
  await assert.rejects(requestJson('/context/api/admin/orders','token',undefined,async () =>
    ({ok:true,status:200,json:async()=>{throw new Error('HTML');}})));
});

test('staff hint points to the panel holding the next step', () => {
  const hint = (status, shipment, payment) => nextHint({order:{status,total:1},shipment,payment});
  assert.match(hint('PROCESSING',null,null), /Tạo vận đơn/);
  assert.match(hint('PROCESSING',{status:'PENDING'},null), /Xuất kho/);
  assert.match(hint('SHIPPED',{status:'FAILED'},null), /giao lại/);
  assert.match(hint('PENDING',null,{method:'VNPAY',status:'PENDING'}), /chưa thanh toán/);
  assert.match(hint('DELIVERED',{status:'DELIVERED'},{method:'COD',status:'PENDING',amount:1}), /COD/);
});
