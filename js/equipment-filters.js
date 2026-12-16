(function () {
    const searchInput = document.querySelector('#equipmentSearchInput');
    const searchButton = document.querySelector('#searchEquipmentButton');
    const clearButton = document.querySelector('#clearEquipmentFilters');
    const applyButton = document.querySelector('#applyEquipmentFilters');
    const conditionFilter = document.querySelector('#equipmentConditionFilter');

    function applyConditionFilter() {
        const host = document.querySelector('#equipmentGrid');
        if (!host) return;

        const selectedCondition = conditionFilter?.value.trim().toUpperCase() || '';
        const cards = host.querySelectorAll('.equipment-card');

        let visibleCount = 0;

        cards.forEach(function (card) {
            const conditionText = card.querySelector('.card-meta span:nth-child(2)');
            const cardCondition = conditionText?.textContent.trim().toUpperCase() || 'GOOD';

            const matches = !selectedCondition || cardCondition === selectedCondition;

            card.style.display = matches ? '' : 'none';

            if (matches) visibleCount++;
        });

        let emptyMessage = host.querySelector('.equipment-condition-empty');

        if (cards.length > 0 && visibleCount === 0) {
            if (!emptyMessage) {
                emptyMessage = document.createElement('div');
                emptyMessage.className = 'loading-card dark equipment-condition-empty';
                emptyMessage.textContent = 'No equipment matches the selected condition.';
                host.appendChild(emptyMessage);
            }
        } else if (emptyMessage) {
            emptyMessage.remove();
        }
    }

    async function searchEquipment() {
        state.equipmentQuery = searchInput.value.trim();
        await loadEquipment();
        applyConditionFilter();
    }

    if (searchButton && searchInput) {
        searchButton.addEventListener('click', searchEquipment);

        searchInput.addEventListener('keydown', function (event) {
            if (event.key === 'Enter') {
                event.preventDefault();
                searchEquipment();
            }
        });
    }

    if (applyButton) {
        applyButton.onclick = async function () {
            await loadEquipment();
            applyConditionFilter();
        };
    }

    if (conditionFilter) {
        conditionFilter.addEventListener('change', applyConditionFilter);
    }

    if (clearButton) {
        clearButton.addEventListener('click', async function () {
            if (searchInput) searchInput.value = '';

            const fields = [
                '#equipmentCategoryFilter',
                '#equipmentConditionFilter',
                '#equipmentLocationFilter',
                '#equipmentMaxPrice'
            ];

            fields.forEach(function (selector) {
                const field = document.querySelector(selector);
                if (field) field.value = '';
            });

            state.equipmentQuery = '';

            await loadEquipment();
            applyConditionFilter();
        });
    }
})();