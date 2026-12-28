package com.tatu.traceability.config;

import com.tatu.traceability.batch.Batch;
import com.tatu.traceability.batch.BatchRepository;
import com.tatu.traceability.event.Event;
import com.tatu.traceability.event.EventRepository;
import com.tatu.traceability.eventitem.EventItem;
import com.tatu.traceability.eventitem.EventItemRepository;
import com.tatu.traceability.eventitem.EventItemRole;
import com.tatu.traceability.item.Item;
import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.location.Location;
import com.tatu.traceability.location.LocationRepository;
import com.tatu.traceability.product.BaseUnit;
import com.tatu.traceability.category.Category;
import com.tatu.traceability.category.CategoryRepository;
import com.tatu.traceability.product.Product;
import com.tatu.traceability.product.ProductRepository;
import com.tatu.traceability.supplier.Supplier;
import com.tatu.traceability.supplier.SupplierRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.List;

@Configuration
@ConditionalOnProperty(name = "app.seed-data", havingValue = "true")
public class DataLoaderConfig {

    @Bean
    public CommandLineRunner loadTestData(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            SupplierRepository supplierRepository,
            BatchRepository batchRepository,
            EventRepository eventRepository,
            EventItemRepository eventItemRepository,
            ItemRepository itemRepository,
            LocationRepository locationRepository) {
        return args -> loadData(productRepository, categoryRepository, supplierRepository, batchRepository, eventRepository, eventItemRepository, itemRepository, locationRepository);
    }

    private void loadData(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            SupplierRepository supplierRepository,
            BatchRepository batchRepository,
            EventRepository eventRepository,
            EventItemRepository eventItemRepository,
            ItemRepository itemRepository,
            LocationRepository locationRepository) {

        Category vegetales = getOrCreateCategory(categoryRepository, "Vegetales");
        Category carnes = getOrCreateCategory(categoryRepository, "Carnes");
        Category lacteos = getOrCreateCategory(categoryRepository, "Lácteos");

        Product tomate = getOrCreateProduct(productRepository, "Tomate", vegetales, BaseUnit.KG);
        Product lechuga = getOrCreateProduct(productRepository, "Lechuga", vegetales, BaseUnit.UNIT);
        Product cebolla = getOrCreateProduct(productRepository, "Cebolla blanca", vegetales, BaseUnit.KG);
        Product pollo = getOrCreateProduct(productRepository, "Pollo entero", carnes, BaseUnit.KG);
        Product queso = getOrCreateProduct(productRepository, "Queso fresco", lacteos, BaseUnit.KG);

        Supplier mercadoLocal = getOrCreateSupplier(supplierRepository, "Mercado Local", "https://mercadolocal.example.com", "+54 11 4000-1000", "Av. Central 123, Buenos Aires");
        Supplier productorRegional = getOrCreateSupplier(supplierRepository, "Productor Regional", "https://productorregional.example.com", "+54 11 4000-2000", "Ruta 8 km 42, Córdoba");
        Supplier polleriaCentral = getOrCreateSupplier(supplierRepository, "Pollería Central", "https://polleriacentral.example.com", "+54 11 4000-3000", "Mercado Central, Nave 3");
        Supplier queseriaRegional = getOrCreateSupplier(supplierRepository, "Quesería Regional", "https://queseriaregional.example.com", "+54 11 4000-4000", "Camino Rural 45, Santa Fe");
        Supplier distribuidorPremium = getOrCreateSupplier(supplierRepository, "Distribuidor Premium", "https://distribuidorpremium.example.com", "+54 11 4000-5000", "Parque Industrial 12, Rosario");
        Supplier distribuidorCentral = getOrCreateSupplier(supplierRepository, "Distribuidor Central", "https://distribuidorcentral.example.com", "+54 11 4000-6000", "Av. Industria 890, La Plata");
        Supplier queseriaArtesanal = getOrCreateSupplier(supplierRepository, "Quesería Artesanal", "https://queseriaartesanal.example.com", "+54 11 4000-7000", "Ruta Provincial 16 km 8, Mendoza");

        linkSuppliersToProduct(productRepository, tomate, Set.of(mercadoLocal, distribuidorPremium));
        linkSuppliersToProduct(productRepository, lechuga, Set.of(productorRegional));
        linkSuppliersToProduct(productRepository, cebolla, Set.of(mercadoLocal, distribuidorCentral));
        linkSuppliersToProduct(productRepository, pollo, Set.of(polleriaCentral));
        linkSuppliersToProduct(productRepository, queso, Set.of(queseriaRegional, queseriaArtesanal));

        LocalDate today = LocalDate.now();
        Batch batch1 = getOrCreateBatch(batchRepository, tomate, mercadoLocal, today.minusDays(2), BigDecimal.valueOf(50), BaseUnit.KG, BigDecimal.valueOf(150), today.plusDays(7));
        Batch batch2 = getOrCreateBatch(batchRepository, lechuga, productorRegional, today.minusDays(3), BigDecimal.valueOf(30), BaseUnit.UNIT, BigDecimal.valueOf(200), today.plusDays(5));
        Batch batch3 = getOrCreateBatch(batchRepository, cebolla, mercadoLocal, today.minusDays(1), BigDecimal.valueOf(25), BaseUnit.KG, BigDecimal.valueOf(120), today.plusDays(14));
        Batch batch4 = getOrCreateBatch(batchRepository, pollo, polleriaCentral, today.minusDays(4), BigDecimal.valueOf(40), BaseUnit.KG, BigDecimal.valueOf(580), today.plusDays(3));
        Batch batch5 = getOrCreateBatch(batchRepository, queso, queseriaRegional, today.minusDays(5), BigDecimal.valueOf(15), BaseUnit.KG, BigDecimal.valueOf(450), today.plusDays(10));
        Batch batch6 = getOrCreateBatch(batchRepository, tomate, distribuidorPremium, today, BigDecimal.valueOf(30), BaseUnit.KG, BigDecimal.valueOf(180), today.plusDays(6));
        Batch batch7 = getOrCreateBatch(batchRepository, lechuga, productorRegional, today.minusDays(1), BigDecimal.valueOf(25), BaseUnit.UNIT, BigDecimal.valueOf(220), today.plusDays(4));
        Batch batch8 = getOrCreateBatch(batchRepository, cebolla, distribuidorCentral, today.minusDays(2), BigDecimal.valueOf(40), BaseUnit.KG, BigDecimal.valueOf(110), today.plusDays(20));
        Batch batch9 = getOrCreateBatch(batchRepository, pollo, polleriaCentral, today.minusDays(6), BigDecimal.valueOf(50), BaseUnit.KG, BigDecimal.valueOf(600), today.plusDays(2));
        Batch batch10 = getOrCreateBatch(batchRepository, queso, queseriaArtesanal, today.minusDays(3), BigDecimal.valueOf(20), BaseUnit.KG, BigDecimal.valueOf(480), today.plusDays(15));

        Event event1 = getOrCreateEvent(eventRepository, EventItemRole.CREACION, LocalDateTime.now(), "Compra de tomates frescos al mercado");
        Event event2 = getOrCreateEvent(eventRepository, EventItemRole.CREACION, LocalDateTime.now(), "Compra de lechugas de productor");
        Event event3 = getOrCreateEvent(eventRepository, EventItemRole.CREACION, LocalDateTime.now(), "Compra de cebollas blancas");
        Event event4 = getOrCreateEvent(eventRepository, EventItemRole.CREACION, LocalDateTime.now(), "Compra de pollos enteros");
        Event event5 = getOrCreateEvent(eventRepository, EventItemRole.CREACION, LocalDateTime.now(), "Compra de queso fresco");

        Location location1 = getOrCreateLocation(locationRepository, 1, "Main fridge", "REFRIGERATED");
        Location location2 = getOrCreateLocation(locationRepository, 2, "Freezer", "REFRIGERATED");
        Location location3 = getOrCreateLocation(locationRepository, 3, "Dry shelf", "AMBIENT");

        Item tomatoItem1 = getOrCreateItem(itemRepository, "Fresh tomatoes batch 1", tomate, batch1, BigDecimal.valueOf(15), BigDecimal.valueOf(12.5), location1, LocalDateTime.now(), today.plusDays(5));
        Item tomatoItem2 = getOrCreateItem(itemRepository, "Fresh tomatoes batch 2", tomate, batch1, BigDecimal.valueOf(20), BigDecimal.valueOf(18), location1, LocalDateTime.now(), today.plusDays(5));
        Item lettuceItem1 = getOrCreateItem(itemRepository, "Crispy lettuce batch 1", lechuga, batch2, BigDecimal.valueOf(10), BigDecimal.valueOf(8), location1, LocalDateTime.now(), today.plusDays(3));
        Item lettuceItem2 = getOrCreateItem(itemRepository, "Crispy lettuce batch 2", lechuga, batch2, BigDecimal.valueOf(12), BigDecimal.valueOf(10.5), location1, LocalDateTime.now(), today.minusDays(1));
        Item onionItem1 = getOrCreateItem(itemRepository, "White onions batch 1", cebolla, batch3, BigDecimal.valueOf(8), BigDecimal.valueOf(6.5), location2, LocalDateTime.now(), today.plusDays(6));
        Item onionItem2 = getOrCreateItem(itemRepository, "White onions batch 2", cebolla, batch3, BigDecimal.valueOf(12), BigDecimal.valueOf(11), location2, LocalDateTime.now(), today.plusDays(12));
        Item chickenItem1 = getOrCreateItem(itemRepository, "Whole chicken batch 1", pollo, batch4, BigDecimal.valueOf(18), BigDecimal.valueOf(15), location3, LocalDateTime.now(), today.minusDays(2));
        Item chickenItem2 = getOrCreateItem(itemRepository, "Whole chicken batch 2", pollo, batch4, BigDecimal.valueOf(22), BigDecimal.valueOf(20), location3, LocalDateTime.now(), today.plusDays(2));
        Item cheeseItem1 = getOrCreateItem(itemRepository, "Fresh cheese batch 1", queso, batch5, BigDecimal.valueOf(6), BigDecimal.valueOf(5.5), location1, LocalDateTime.now(), today.plusDays(7));
        Item cheeseItem2 = getOrCreateItem(itemRepository, "Fresh cheese batch 2", queso, batch5, BigDecimal.valueOf(9), BigDecimal.valueOf(8), location1, LocalDateTime.now(), today.minusDays(5));

        createItemHistory(eventRepository, eventItemRepository, tomatoItem1, event1, BigDecimal.valueOf(15), BaseUnit.KG, BigDecimal.valueOf(12.5));
        createItemHistory(eventRepository, eventItemRepository, tomatoItem2, event1, BigDecimal.valueOf(20), BaseUnit.KG, BigDecimal.valueOf(18));
        createItemHistory(eventRepository, eventItemRepository, lettuceItem1, event2, BigDecimal.valueOf(10), BaseUnit.UNIT, BigDecimal.valueOf(8));
        createItemHistory(eventRepository, eventItemRepository, lettuceItem2, event2, BigDecimal.valueOf(12), BaseUnit.UNIT, BigDecimal.valueOf(10.5));
        createItemHistory(eventRepository, eventItemRepository, onionItem1, event3, BigDecimal.valueOf(8), BaseUnit.KG, BigDecimal.valueOf(6.5));
        createItemHistory(eventRepository, eventItemRepository, onionItem2, event3, BigDecimal.valueOf(12), BaseUnit.KG, BigDecimal.valueOf(11));
        createItemHistory(eventRepository, eventItemRepository, chickenItem1, event4, BigDecimal.valueOf(18), BaseUnit.KG, BigDecimal.valueOf(15));
        createItemHistory(eventRepository, eventItemRepository, chickenItem2, event4, BigDecimal.valueOf(22), BaseUnit.KG, BigDecimal.valueOf(20));
        createItemHistory(eventRepository, eventItemRepository, cheeseItem1, event5, BigDecimal.valueOf(6), BaseUnit.KG, BigDecimal.valueOf(5.5));
        createItemHistory(eventRepository, eventItemRepository, cheeseItem2, event5, BigDecimal.valueOf(9), BaseUnit.KG, BigDecimal.valueOf(8));
    }

    private Category getOrCreateCategory(CategoryRepository repository, String name) {
        return repository.findByNameIgnoreCase(name)
                .orElseGet(() -> repository.save(Category.builder().name(name).build()));
    }

    private Product getOrCreateProduct(ProductRepository repository, String name, Category category, BaseUnit baseUnit) {
        Product product = repository.findByNameIgnoreCase(name)
                .orElseGet(() -> repository.save(Product.builder()
                        .name(name)
                        .category(category)
                        .baseUnit(baseUnit)
                        .active(true)
                        .build()));
        product.setInventoryHistory(true);
        return repository.save(product);
    }

    private Supplier getOrCreateSupplier(SupplierRepository repository, String name, String web, String phone, String address) {
        return repository.findByNameIgnoreCase(name)
                .orElseGet(() -> repository.save(Supplier.builder()
                        .name(name)
                        .web(web)
                        .phone(phone)
                        .address(address)
                        .build()));
    }

    private Batch getOrCreateBatch(
            BatchRepository repository,
            Product product,
            Supplier supplier,
            LocalDate intakeDate,
            BigDecimal originalQuantity,
            BaseUnit unit,
            BigDecimal price,
            LocalDate originalExpirationDate) {
        return repository.findAll()
                .stream()
                .filter(batch -> batch.getProduct() != null && batch.getProduct().getId().equals(product.getId()))
                .filter(batch -> batch.getSupplier() != null && supplier != null && batch.getSupplier().getId().equals(supplier.getId()))
                .filter(batch -> batch.getIntakeDate() != null && batch.getIntakeDate().equals(intakeDate))
                .findFirst()
                .orElseGet(() -> repository.save(Batch.builder()
                        .product(product)
                        .supplier(supplier)
                        .intakeDate(intakeDate)
                        .originalQuantity(originalQuantity)
                        .price(price)
                        .originalExpirationDate(originalExpirationDate)
                        .build()));
    }

    private Event getOrCreateEvent(EventRepository repository, EventItemRole role, LocalDateTime eventDate, String description) {
        return repository.findAll().stream()
                .filter(existing -> existing.getRole() == role)
                .findFirst()
                .orElseGet(() -> repository.save(Event.builder()
                        .role(role)
                        .eventDate(eventDate)
                        .description(description)
                        .build()));
    }

    private Location getOrCreateLocation(LocationRepository repository, Integer id, String name, String type) {
        return repository.findById(id)
                .orElseGet(() -> repository.save(Location.builder()
                        .name(name)
                        .type(type)
                        .active(true)
                        .build()));
    }

    private Item getOrCreateItem(
            ItemRepository repository,
            String name,
            Product product,
            Batch batch,
            BigDecimal initialQuantity,
            BigDecimal currentQuantity,
            Location location,
            LocalDateTime createdDate,
            LocalDate expirationDate) {
        return repository.findAll()
                .stream()
                .filter(item -> name.equalsIgnoreCase(item.getName()))
                .findFirst()
                .orElseGet(() -> repository.save(Item.builder()
                        .name(name)
                        .product(product)
                        .batch(batch)
                        .initialQuantity(initialQuantity)
                        .batchAllocationQuantity(batch == null ? BigDecimal.ZERO : initialQuantity)
                        .currentQuantity(currentQuantity)
                        .location(location)
                        .createdDate(createdDate)
                        .expirationDate(expirationDate)
                        .build()));
    }

    private EventItem getOrCreateEventItem(
            EventItemRepository repository,
            Event event,
            Item item,
            BigDecimal quantity,
            BigDecimal quantityBefore,
            BigDecimal quantityAfter) {
        return repository.findByEventId(event.getId()).stream()
               .filter(existing -> existing.getItem() != null && existing.getItem().getId().equals(item.getId()))
               .findFirst()
               .orElseGet(() -> repository.save(EventItem.builder()
                       .event(event)
                       .item(item)
                       .name(item.getName())
                       .quantity(quantity)
                       .quantityBefore(quantityBefore)
                       .quantityAfter(quantityAfter)
                       .build()));
    }

    private void createItemHistory(
            EventRepository eventRepository,
            EventItemRepository eventItemRepository,
            Item item,
            Event baseEvent,
            BigDecimal initialQuantity,
            BaseUnit unit,
            BigDecimal currentQuantity) {
        String slug = item.getName().replaceAll("[^a-zA-Z0-9]", "").toUpperCase();

        Event intake = getOrCreateEvent(eventRepository, EventItemRole.CREACION, LocalDateTime.now(), "Ingreso inicial para el item");
        Event transfer = getOrCreateEvent(eventRepository, EventItemRole.TRANSFORMACION, LocalDateTime.now().plusMinutes(10), "Cambio de ubicación");
        Event consumption = getOrCreateEvent(eventRepository, EventItemRole.CONSUMO, LocalDateTime.now().plusMinutes(20), "Consumo operativo");
        Event waste = getOrCreateEvent(eventRepository, EventItemRole.DESCARTE, LocalDateTime.now().plusMinutes(30), "Pérdida de inventario");
        Event adjustment = getOrCreateEvent(eventRepository, EventItemRole.AJUSTE_NEGATIVO, LocalDateTime.now().plusMinutes(40), "Ajuste de stock");

        getOrCreateEventItem(eventItemRepository, intake, item, initialQuantity, BigDecimal.ZERO, currentQuantity);
        getOrCreateEventItem(eventItemRepository, transfer, item, initialQuantity.multiply(new BigDecimal("0.15")), currentQuantity, currentQuantity.subtract(initialQuantity.multiply(new BigDecimal("0.15"))));
        getOrCreateEventItem(eventItemRepository, consumption, item, initialQuantity.multiply(new BigDecimal("0.20")), currentQuantity.subtract(initialQuantity.multiply(new BigDecimal("0.15"))), currentQuantity.subtract(initialQuantity.multiply(new BigDecimal("0.35"))));
        getOrCreateEventItem(eventItemRepository, waste, item, initialQuantity.multiply(new BigDecimal("0.05")), currentQuantity.subtract(initialQuantity.multiply(new BigDecimal("0.35"))), currentQuantity.subtract(initialQuantity.multiply(new BigDecimal("0.40"))));
        getOrCreateEventItem(eventItemRepository, adjustment, item, initialQuantity.multiply(new BigDecimal("0.02")), currentQuantity.subtract(initialQuantity.multiply(new BigDecimal("0.40"))), currentQuantity.subtract(initialQuantity.multiply(new BigDecimal("0.42"))));

        if (baseEvent != null) {
            getOrCreateEventItem(eventItemRepository, baseEvent, item, initialQuantity, BigDecimal.ZERO, currentQuantity);
        }
    }

    private void linkSuppliersToProduct(ProductRepository repository, Product product, Set<Supplier> suppliers) {
        if (product == null || suppliers == null || suppliers.isEmpty()) {
            return;
        }

        product.setSuppliers(new java.util.HashSet<>(suppliers));
        repository.save(product);
    }
}
