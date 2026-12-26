package com.example.bth5report.service;

import com.example.bth5report.client.OrderClient;
import com.example.bth5report.client.ProductClient;
import com.example.bth5report.dto.*;
import com.example.bth5report.model.ReportRun;
import com.example.bth5report.model.ProductCost;
import com.example.bth5report.repository.ProductCostRepository;
import com.example.bth5report.repository.ReportRunRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReportService {
    private final ProductClient productClient;
    private final OrderClient orderClient;
    private final ProductCostRepository costRepository;
    private final ReportRunRepository reportRepository;
    public ReportService(ProductClient products,OrderClient orders,
                         ProductCostRepository costs,ReportRunRepository reports) {
        productClient=products;orderClient=orders;costRepository=costs;reportRepository=reports;
    }
    @Transactional
    public ReportResponse generate() { return generate(null); }
    @Transactional
    public ReportResponse generate(GenerateReportRequest expected) {
        var products=productClient.getProducts();
        var orders=orderClient.getOrders();
        Map<Long,java.math.BigDecimal> costs=costRepository.findAll().stream()
                .collect(Collectors.toMap(ProductCost::getProductId,ProductCost::getUnitCost));
        ReportMath.Result computed=ReportMath.calculate(products,orders,costs);
        // Client-supplied values are optional expected totals, never authoritative sales data.
        if(expected!=null) {
            var order=computed.orders().stream().filter(o->o.id().equals(expected.orderId())&&o.countedAsSale()).findFirst()
                .orElseThrow(()->new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Expected completed order not found"));
            if(order.items().size()!=expected.items().size() || expected.items().stream().map(GenerateReportRequest.Line::productId).distinct().count()!=expected.items().size())
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Expected items do not match the completed order");
            for(var e:expected.items()){
                var actual=order.items().stream().filter(i->i.productId().equals(e.productId())).findFirst()
                    .orElseThrow(()->new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Expected product not found"));
                if(actual.quantity()!=e.totalSold()||actual.revenue().compareTo(e.revenue())!=0||actual.cost().compareTo(e.cost())!=0)
                    throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Expected totals differ from trusted order/cost data");
            }
        }
        ReportRun report=reportRepository.saveAndFlush(new ReportRun(computed));
        return ReportResponse.from(report);
    }
    @Transactional(readOnly=true)
    public ReportResponse get(Long id) {
        return ReportResponse.from(reportRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,"Report " + id + " not found")));
    }
    @Transactional(readOnly=true)
    public ReportResponse latest() {
        return ReportResponse.from(reportRepository.findFirstByOrderByIdDesc().orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,"No reports yet. POST /reports/generate first.")));
    }
    @Transactional(readOnly=true)
    public List<ReportSummary> all() {
        return reportRepository.findAll(Sort.by(Sort.Direction.DESC,"id")).stream()
                .map(ReportSummary::from).toList();
    }
}
