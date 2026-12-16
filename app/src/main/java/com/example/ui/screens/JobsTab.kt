package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AgencyInfo
import com.example.model.JobCategory
import com.example.model.JobListing
import com.example.model.TargetCountry
import com.example.ui.theme.VillaDeepBlue
import com.example.ui.theme.VillaEmerald
import com.example.ui.theme.VillaEmeraldContainer
import com.example.ui.theme.VillaGoldContainer
import com.example.ui.theme.VillaNavy
import com.example.ui.theme.VillaOnGoldContainer
import com.example.ui.theme.VillaSkyBlue
import com.example.ui.theme.VillaSkyContainer
import com.example.ui.theme.VillaWhatsAppGreen
import com.example.util.dialApplyNumber
import com.example.util.openWhatsApp

@Composable
fun JobsTab(
  jobs: List<JobListing>,
  selectedCountry: TargetCountry?,
  searchQuery: String,
  onSelectCountry: (TargetCountry?) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onJobClick: (JobListing) -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = onSearchQueryChange,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("jobs_search_input"),
          placeholder = { Text("Search driver, nurse, caregiver, waiter, farm, Poland...") },
          leadingIcon = {
            Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(imageVector = Icons.Rounded.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
        )

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item {
            FilterChip(
              selected = selectedCountry == null,
              onClick = { onSelectCountry(null) },
              label = { Text("All (${TargetCountry.entries.size})") },
              modifier = Modifier.testTag("country_chip_all"),
            )
          }
          items(TargetCountry.entries) { country ->
            FilterChip(
              selected = selectedCountry == country,
              onClick = {
                onSelectCountry(if (selectedCountry == country) null else country)
              },
              label = { Text("${country.flagEmoji} ${country.displayName}") },
              modifier = Modifier.testTag("country_chip_${country.name.lowercase()}"),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${jobs.size} Visa-Sponsored Roles",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "60-Day Processing",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      if (jobs.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.WorkOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(48.dp),
            )
            Text(
              text = "No matching roles found",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Try clearing your search or selecting All countries.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
              onClick = {
                onSelectCountry(null)
                onSearchQueryChange("")
              },
            ) {
              Text("Reset Filters")
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(jobs, key = { it.id }) { job ->
            JobListingCard(job = job, onClick = { onJobClick(job) })
          }
        }
      }
    }
  }
}

@Composable
private fun JobListingCard(
  job: JobListing,
  onClick: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.large)
      .clickable(onClick = onClick)
      .testTag("job_card_${job.id}"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(VillaSkyContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = categoryIcon(job.category),
            contentDescription = null,
            tint = VillaDeepBlue,
            modifier = Modifier.size(26.dp),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = job.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Business,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = job.companyName,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.LocationOn,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${job.country.flagEmoji} ${job.fullLocation}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = VillaEmeraldContainer,
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = job.salaryRange,
            style = MaterialTheme.typography.labelMedium,
            color = VillaEmerald,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Surface(
            color = VillaGoldContainer,
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = "${job.processingDays} Days",
              style = MaterialTheme.typography.labelSmall,
              color = VillaOnGoldContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          Surface(
            color = VillaSkyContainer,
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = "Loan Eligible",
              style = MaterialTheme.typography.labelSmall,
              color = VillaNavy,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun JobDetailScreen(
  job: JobListing,
  onBack: () -> Unit,
  onOpenApplyForm: () -> Unit,
  onPayNow: () -> Unit,
) {
  val context = LocalContext.current

  BackHandler(onBack = onBack)

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("job_detail_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back to jobs list",
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "Job Requirements & Sponsorship",
          style = MaterialTheme.typography.titleLarge,
        )
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(VillaNavy, VillaDeepBlue)))
            .padding(18.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "${job.country.flagEmoji} ${job.country.displayName} • ${job.country.regionTag}",
              style = MaterialTheme.typography.labelLarge,
              color = VillaSkyBlue,
            )
            Text(
              text = job.title,
              style = MaterialTheme.typography.headlineSmall,
              color = Color.White,
            )
            Text(
              text = "${job.companyName} — ${job.cityLocation}",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White.copy(alpha = 0.88f),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(color = VillaEmeraldContainer, shape = RoundedCornerShape(50)) {
                Text(
                  text = job.salaryRange,
                  style = MaterialTheme.typography.labelMedium,
                  color = VillaEmerald,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
              Surface(color = VillaGoldContainer, shape = RoundedCornerShape(50)) {
                Text(
                  text = "${job.processingDays}-Day Processing",
                  style = MaterialTheme.typography.labelMedium,
                  color = VillaOnGoldContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
            }
          }
        }
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Role Overview",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = job.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "Contract: ${job.contractDuration}  •  ${job.visaType}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Detailed Requirements",
            style = MaterialTheme.typography.titleMedium,
          )
          job.requirements.forEach { req ->
            Row(verticalAlignment = Alignment.Top) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = VillaEmerald,
                modifier = Modifier
                  .padding(top = 2.dp)
                  .size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = req,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

          Text(
            text = "Package Benefits",
            style = MaterialTheme.typography.titleMedium,
          )
          job.benefits.forEach { benefit ->
            Row(verticalAlignment = Alignment.Top) {
              Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                  .padding(top = 2.dp)
                  .size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = benefit,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = VillaSkyContainer.copy(alpha = 0.5f)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Payments,
              contentDescription = null,
              tint = VillaDeepBlue,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Financing & Payment Information",
              style = MaterialTheme.typography.titleSmall,
              color = VillaNavy,
            )
          }
          Text(
            text = "• Loan Program: Starting from 2,000,000 UGX (USD $500)\n• Full Input Package: 8,500,000 UGX (USD $2,000)\n• Official Payment: ${AgencyInfo.CONTACT_PHONE} (${AgencyInfo.PAYMENT_ACCOUNT_NAME})",
            style = MaterialTheme.typography.bodySmall,
            color = VillaNavy,
          )
        }
      }

      Button(
        onClick = onOpenApplyForm,
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("job_detail_direct_apply_button"),
        shape = MaterialTheme.shapes.medium,
      ) {
        Text("Direct Apply (Submit Visa & Loan Form)", style = MaterialTheme.typography.labelLarge)
      }

      Button(
        onClick = onPayNow,
        colors = ButtonDefaults.buttonColors(containerColor = VillaEmerald),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("job_detail_pay_now_button"),
        shape = MaterialTheme.shapes.medium,
      ) {
        Icon(
          imageVector = Icons.Rounded.Payments,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Pay Now (Loan from 2M UGX / Full 8.5M UGX)",
          color = Color.White,
          style = MaterialTheme.typography.labelLarge,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = { dialApplyNumber(context) },
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("job_detail_call_button"),
          shape = MaterialTheme.shapes.small,
        ) {
          Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Apply Now", maxLines = 1)
        }

        Button(
          onClick = {
            openWhatsApp(
              context,
              "Hello Villa Travel Expert, I want to apply for ${job.title} at ${job.companyName} (${job.fullLocation}) under the 60-day loan/sponsorship program.",
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = VillaWhatsAppGreen),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("job_detail_whatsapp_button"),
          shape = MaterialTheme.shapes.small,
        ) {
          Text("WhatsApp Apply", color = Color.White, maxLines = 1)
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

private fun categoryIcon(category: JobCategory): ImageVector = when (category) {
  JobCategory.TRANSPORT -> Icons.Rounded.LocalShipping
  JobCategory.HOSPITALITY -> Icons.Rounded.Restaurant
  JobCategory.AGRICULTURE -> Icons.Rounded.Agriculture
  JobCategory.HEALTHCARE -> Icons.Rounded.LocalHospital
  JobCategory.RETAIL -> Icons.Rounded.Security
  JobCategory.EDUCATION -> Icons.Rounded.School
}
