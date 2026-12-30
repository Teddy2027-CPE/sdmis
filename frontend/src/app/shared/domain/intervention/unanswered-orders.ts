import { Component, computed, input } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { Notice } from '../../ui/notice/notice';
import { formatVehicleName } from '../vehicle/vehicle-name';
import type { UnansweredOrder } from './vehicle-order.dto';

@Component({
  selector: 'app-unanswered-orders',
  imports: [Notice, TranslocoPipe],
  templateUrl: './unanswered-orders.html',
})
export class UnansweredOrders {
  readonly orders = input.required<readonly UnansweredOrder[]>();

  protected readonly missionOrderVehicles = computed(() => this.listVehicles('MISSION_ORDER'));
  protected readonly cancellationVehicles = computed(() => this.listVehicles('CANCELLATION'));

  private listVehicles(orderType: UnansweredOrder['orderType']): string {
    return this.orders()
      .filter((order) => order.orderType === orderType)
      .map(formatVehicleName)
      .join(', ');
  }
}
