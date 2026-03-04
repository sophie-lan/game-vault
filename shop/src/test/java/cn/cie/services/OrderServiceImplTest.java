package cn.cie.services;

import cn.cie.entity.Game;
import cn.cie.entity.Order;
import cn.cie.entity.Orderitem;
import cn.cie.entity.Ordermapper;
import cn.cie.mapper.*;
import cn.cie.services.impl.OrderServiceImpl;
import cn.cie.utils.MsgCenter;
import cn.cie.utils.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * OrderServiceImpl 单元测试
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock private OrderMapper orderMapper;
    @Mock private OrderitemMapper orderitemMapper;
    @Mock private GameMapper gameMapper;
    @Mock private OrdermapperMapper ordermapperMapper;
    @Mock private CodeMapper codeMapper;

    @InjectMocks
    private OrderServiceImpl orderService;

    // ═══════════════════ addOrders() ═══════════════════

    @Test
    void addOrders_gameNotAvailable_fails() {
        Game game = new Game();
        game.setStat(Game.STAT_PRE); // 预发布，不可购买
        when(gameMapper.selectById(1)).thenReturn(game);
        doAnswer(inv -> { ((Order) inv.getArgument(0)).setId(100); return 1; })
                .when(orderMapper).insert(any(Order.class));

        Result result = orderService.addOrders(1, Arrays.asList(1));

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_PARAMS, result.getMsg());
    }

    @Test
    void addOrders_singleGame_calculatesPrice() {
        Game game = new Game();
        game.setId(1);
        game.setStat(Game.STAT_OK);
        game.setPrice(100.0);
        game.setDiscount(80.0); // 折后价
        when(gameMapper.selectById(1)).thenReturn(game);
        doAnswer(inv -> { ((Order) inv.getArgument(0)).setId(10); return 1; })
                .when(orderMapper).insert(any(Order.class));
        doAnswer(inv -> { ((Orderitem) inv.getArgument(0)).setId(20); return 1; })
                .when(orderitemMapper).insert(any(Orderitem.class));

        Result result = orderService.addOrders(1, Arrays.asList(1));

        assertTrue(result.isSuccess());
        // 验证 orderMapper.update 被调用，且总价为折后价 80.0
        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderMapper).update(captor.capture());
        assertEquals(80.0, captor.getValue().getPrice());
    }

    @Test
    void addOrders_multipleGames_sumsPrices() {
        Game g1 = new Game(); g1.setId(1); g1.setStat(Game.STAT_OK);
        g1.setPrice(50.0); g1.setDiscount(40.0);

        Game g2 = new Game(); g2.setId(2); g2.setStat(Game.STAT_OK);
        g2.setPrice(60.0); g2.setDiscount(50.0);

        when(gameMapper.selectById(1)).thenReturn(g1);
        when(gameMapper.selectById(2)).thenReturn(g2);
        doAnswer(inv -> { ((Order) inv.getArgument(0)).setId(10); return 1; })
                .when(orderMapper).insert(any(Order.class));
        doAnswer(inv -> { ((Orderitem) inv.getArgument(0)).setId(20); return 1; })
                .when(orderitemMapper).insert(any(Orderitem.class));

        orderService.addOrders(1, Arrays.asList(1, 2));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderMapper).update(captor.capture());
        assertEquals(90.0, captor.getValue().getPrice(), 0.001);
    }

    // ═══════════════════ cancelOrder() ═══════════════════

    @Test
    void cancelOrder_orderNotFound_fails() {
        when(orderMapper.selectById(999)).thenReturn(null);

        Result result = orderService.cancelOrder(1, 999);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_PARAMS, result.getMsg());
    }

    @Test
    void cancelOrder_userMismatch_fails() {
        Order order = new Order();
        order.setUid(2); // 属于用户 2
        when(orderMapper.selectById(1)).thenReturn(order);

        Result result = orderService.cancelOrder(1, 1); // 用户 1 尝试取消

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_PARAMS, result.getMsg());
    }

    @Test
    void cancelOrder_success_setsStatCancel() {
        Order order = new Order();
        order.setId(1);
        order.setUid(1);
        when(orderMapper.selectById(1)).thenReturn(order);
        when(orderMapper.update(any())).thenReturn(1);

        Result result = orderService.cancelOrder(1, 1);

        assertTrue(result.isSuccess());
        assertEquals(Order.STAT_CANCEL, order.getStat());
    }

    // ═══════════════════ pay() ═══════════════════

    @Test
    void pay_orderNotFound_fails() {
        when(orderMapper.selectById(999)).thenReturn(null);

        Result result = orderService.pay(1, 999);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_PARAMS, result.getMsg());
    }

    @Test
    void pay_userMismatch_fails() {
        Order order = new Order();
        order.setUid(2);
        when(orderMapper.selectById(1)).thenReturn(order);

        Result result = orderService.pay(1, 1);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_PARAMS, result.getMsg());
    }

    @Test
    void pay_success_generatesActivationCodes() {
        Order order = new Order();
        order.setId(1);
        order.setUid(1);
        when(orderMapper.selectById(1)).thenReturn(order);

        Orderitem item = new Orderitem();
        item.setId(10);
        item.setGid(1);
        when(ordermapperMapper.selectByOrder(1)).thenReturn(Arrays.asList(10));
        when(orderitemMapper.selectByIds(Arrays.asList(10))).thenReturn(Arrays.asList(item));
        doAnswer(inv -> { ((cn.cie.entity.Code) inv.getArgument(0)).setId(5); return 1; })
                .when(codeMapper).insert(any());

        Result result = orderService.pay(1, 1);

        assertTrue(result.isSuccess());
        assertEquals(Order.STAT_PAY, order.getStat());
        // 每个订单项都应生成一个激活码
        verify(codeMapper, times(1)).insert(any());
        // 激活码 id 应回填到订单项
        assertEquals(5, item.getCode());
    }

    // ═══════════════════ autoCancelOrder() ═══════════════════

    @Test
    void autoCancelOrder_callsMapperWithCorrectStats() {
        orderService.autoCancelOrder();

        verify(orderMapper).updateStatByDate(
                eq(Order.STAT_NOT_PAY),
                eq(Order.STAT_CANCEL),
                any()
        );
    }

    // ═══════════════════ exists() ═══════════════════

    @Test
    void exists_orderFound_returnsTrue() {
        when(orderMapper.selectById(1)).thenReturn(new Order());
        assertTrue(orderService.exists(1));
    }

    @Test
    void exists_orderNotFound_returnsFalse() {
        when(orderMapper.selectById(999)).thenReturn(null);
        assertFalse(orderService.exists(999));
    }
}
