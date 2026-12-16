import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Provides DSA sorting algorithms (Merge Sort and Quick Sort) to organize
 * tourist destinations by rating, cost, duration, or user priority.
 */
public class SortingUtility {

    /**
     * Sorts destinations by rating (highest first) using Merge Sort.
     */
    public static List<Destination> sortByRating(List<Destination> destinations) {
        List<Destination> result = new ArrayList<>(destinations);
        if (result.size() <= 1) {
            return result;
        }
        Comparator<Destination> comparator = (a, b) -> {
            int cmp = Double.compare(b.getRating(), a.getRating());
            return cmp != 0 ? cmp : Double.compare(a.getEntryFee(), b.getEntryFee());
        };
        mergeSort(result, 0, result.size() - 1, comparator);
        return result;
    }

    /**
     * Sorts destinations by entry fee (lowest first) using Quick Sort.
     */
    public static List<Destination> sortByCost(List<Destination> destinations) {
        List<Destination> result = new ArrayList<>(destinations);
        if (result.size() <= 1) {
            return result;
        }
        Comparator<Destination> comparator = (a, b) -> {
            int cmp = Double.compare(a.getEntryFee(), b.getEntryFee());
            return cmp != 0 ? cmp : Double.compare(b.getRating(), a.getRating());
        };
        quickSort(result, 0, result.size() - 1, comparator);
        return result;
    }

    /**
     * Sorts destinations by visit duration (shortest first) using Merge Sort.
     */
    public static List<Destination> sortByDuration(List<Destination> destinations) {
        List<Destination> result = new ArrayList<>(destinations);
        if (result.size() <= 1) {
            return result;
        }
        Comparator<Destination> comparator = (a, b) -> {
            int cmp = Double.compare(a.getVisitDuration(), b.getVisitDuration());
            return cmp != 0 ? cmp : Double.compare(b.getRating(), a.getRating());
        };
        mergeSort(result, 0, result.size() - 1, comparator);
        return result;
    }

    /**
     * Sorts destinations by composite priority score (category match + rating - cost factor)
     * using Quick Sort.
     */
    public static List<Destination> sortByPriority(List<Destination> destinations, String preferredCategory) {
        List<Destination> result = new ArrayList<>(destinations);
        if (result.size() <= 1) {
            return result;
        }
        Comparator<Destination> comparator = (a, b) -> {
            double scoreA = computePriorityScore(a, preferredCategory);
            double scoreB = computePriorityScore(b, preferredCategory);
            return Double.compare(scoreB, scoreA);
        };
        quickSort(result, 0, result.size() - 1, comparator);
        return result;
    }

    public static double computePriorityScore(Destination dest, String preferredCategory) {
        double categoryBonus = 0.0;
        if (preferredCategory != null && !preferredCategory.equalsIgnoreCase("Any Category")
                && dest.getCategory().equalsIgnoreCase(preferredCategory)) {
            categoryBonus = 4.0;
        }
        return categoryBonus + (dest.getRating() * 2.0) - (dest.getEntryFee() / 1000.0);
    }

    private static void mergeSort(List<Destination> list, int left, int right, Comparator<Destination> comp) {
        if (left >= right) {
            return;
        }
        int mid = left + (right - left) / 2;
        mergeSort(list, left, mid, comp);
        mergeSort(list, mid + 1, right, comp);
        merge(list, left, mid, right, comp);
    }

    private static void merge(List<Destination> list, int left, int mid, int right, Comparator<Destination> comp) {
        List<Destination> leftList = new ArrayList<>(list.subList(left, mid + 1));
        List<Destination> rightList = new ArrayList<>(list.subList(mid + 1, right + 1));

        int i = 0, j = 0, k = left;
        while (i < leftList.size() && j < rightList.size()) {
            if (comp.compare(leftList.get(i), rightList.get(j)) <= 0) {
                list.set(k++, leftList.get(i++));
            } else {
                list.set(k++, rightList.get(j++));
            }
        }
        while (i < leftList.size()) {
            list.set(k++, leftList.get(i++));
        }
        while (j < rightList.size()) {
            list.set(k++, rightList.get(j++));
        }
    }

    private static void quickSort(List<Destination> list, int low, int high, Comparator<Destination> comp) {
        if (low < high) {
            int pivotIndex = partition(list, low, high, comp);
            quickSort(list, low, pivotIndex - 1, comp);
            quickSort(list, pivotIndex + 1, high, comp);
        }
    }

    private static int partition(List<Destination> list, int low, int high, Comparator<Destination> comp) {
        Destination pivot = list.get(high);
        int i = low - 1;
        for (int j = low; j < high; j++) {
            if (comp.compare(list.get(j), pivot) <= 0) {
                i++;
                swap(list, i, j);
            }
        }
        swap(list, i + 1, high);
        return i + 1;
    }

    private static void swap(List<Destination> list, int i, int j) {
        Destination temp = list.get(i);
        list.set(i, list.get(j));
        list.set(j, temp);
    }
}
