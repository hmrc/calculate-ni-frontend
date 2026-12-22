/*
 * Copyright 2024 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package eoi

import io.circe.*, io.circe.generic.semiauto.*, io.circe.parser.*, io.circe.syntax.*
import java.time.LocalDate
import spire.math.Interval
import spire.math.interval.*
import cats.implicits.*

object EoiJsonEncoding {

  // Todo enumeratum? Scala 3 enum backporting? 
  given class1BandKeyEncoder: KeyEncoder[Class1Band] = new KeyEncoder[Class1Band] {
    import Class1Band.*
    def apply(in: Class1Band): String = in match {
      case BelowLEL => "BelowLEL"
      case LELToET => "LELToET"
      case LELToPT => "LELToPT"
      case PTToUAP => "PTToUAP"
      case PTToUEL => "PTToUEL"
      case ETToUEL => "ETToUEL"
      case UAPToUEL => "UAPToUEL"
      case AboveUEL => "AboveUEL"
    }
  }

  given class1BandKeyDecoder: KeyDecoder[Class1Band] = new KeyDecoder[Class1Band] {
    def apply(in: String): Option[Class1Band] = Class1Band.fromString(in)
  }

  given dateKeyEncoder: KeyEncoder[LocalDate] = new KeyEncoder[LocalDate] {
    def apply(in: LocalDate): String = in.toString()
  }

  given intervalKeyEncoder[A](using inner: KeyEncoder[A]): KeyEncoder[Interval[A]] = new KeyEncoder[Interval[A]] {
    def apply(i: Interval[A]): String = {

      val l = i.lowerBound match {
        case Closed(c) => "[" + inner(c)
        case Open(o) => "(" + inner(o)
        case EmptyBound() | Unbound() => "(inf"
      }

      val u = i.upperBound match {
        case Closed(c) => inner(c) + "]"
        case Open(o) => inner(o) + ")"
        case EmptyBound() | Unbound() => "inf)"          
      }

      l + "," + u
    }
  }

  given charKeyEncoder: KeyEncoder[Char] = summon[KeyEncoder[String]].contramap(_.toString)

  given classFourEncoder: Encoder[ClassFour] = deriveEncoder[ClassFour]
  given classFourDecoder: Decoder[ClassFour] = deriveDecoder[ClassFour]

  given intervalMoneyEncoder: Encoder[Interval[Money]] = deriveEncoder[Interval[Money]]
  given intervalMoneyDecoder: Decoder[Interval[Money]] = deriveDecoder[Interval[Money]]

  given limitEncoder: Encoder[Limit] = deriveEncoder[Limit]
  given limitDecoder: Decoder[Limit] = deriveDecoder[Limit]

  given classTwoRatesEncoder: Encoder[ClassTwoRates] = deriveEncoder[ClassTwoRates]
  given classTwoRatesDecoder: Decoder[ClassTwoRates] = deriveDecoder[ClassTwoRates]

  given taxYearBandLimitsEncoder: Encoder[TaxYearBandLimits] = deriveEncoder[TaxYearBandLimits]
  given taxYearBandLimitsDecoder: Decoder[TaxYearBandLimits] = deriveDecoder[TaxYearBandLimits]

  given grossPayExceptionEncoder: Encoder[GrossPayException] = deriveEncoder[GrossPayException]
  given grossPayExceptionDecoder: Decoder[GrossPayException] = deriveDecoder[GrossPayException]

  given vagueRateDefinitionEncoder: Encoder[RateDefinition.VagueRateDefinition] = deriveEncoder[RateDefinition.VagueRateDefinition]
  given vagueRateDefinitionDecoder: Decoder[RateDefinition.VagueRateDefinition] = deriveDecoder[RateDefinition.VagueRateDefinition]

  given classTwoVagueEncoder: Encoder[ClassTwo.ClassTwoVague] = deriveEncoder[ClassTwo.ClassTwoVague]
  given classTwoVagueDecoder: Decoder[ClassTwo.ClassTwoVague] = deriveDecoder[ClassTwo.ClassTwoVague]

  given classThreeVagueEncoder: Encoder[ClassThree.ClassThreeVague] = deriveEncoder[ClassThree.ClassThreeVague]
  given classThreeVagueDecoder: Decoder[ClassThree.ClassThreeVague] = deriveDecoder[ClassThree.ClassThreeVague]

  given configurationPeriodEncoder: Encoder[ConfigurationPeriod] = deriveEncoder[ConfigurationPeriod]
  given configurationPeriodDecoder: Decoder[ConfigurationPeriod] = deriveDecoder[ConfigurationPeriod]

  given configurationEncoder: Encoder[Configuration] = deriveEncoder[Configuration]
  given configurationDecoder: Decoder[Configuration] = deriveDecoder[Configuration]

  def toJson(in: Configuration): Json = in.asJson

  given dateKeyDecoder: KeyDecoder[LocalDate] = new KeyDecoder[LocalDate] {
    def apply(in: String): Option[LocalDate] = util.Try{LocalDate.parse(in)}.toOption
  }

  given intervalKeyDecoder[A](using inner: KeyDecoder[A], order: spire.algebra.Order[A]): KeyDecoder[Interval[A]] = new KeyDecoder[Interval[A]] {
    def apply(key: String): Option[Interval[A]] = {
      key.split(",").toList match {
        case (l::h::Nil) =>
          val lP: Option[Bound[A]] = l match {
            case "(inf" | "[inf" => Some(Unbound())
            case x if x.startsWith("(") => inner(x.drop(1)).map(Open(_))
            case x if x.startsWith("[") => inner(x.drop(1)).map(Closed(_))              
            case _ => None
          }

          val hP: Option[Bound[A]] = h match {
            case "inf)" | "inf]" => Some(Unbound())
            case x if x.endsWith(")") => inner(x.dropRight(1)).map(Open(_))
            case x if x.endsWith("]") => inner(x.dropRight(1)).map(Closed(_))              
            case _ => None
          }
          (lP, hP).mapN(Interval.fromBounds(_,_))
        case _ => None
      }
    }
  }

  given charKeyDecoder: KeyDecoder[Char] = new KeyDecoder[Char] {
    def apply(key: String): Option[Char] = key.toList match {
      case (h::Nil) => Some(h)
      case _ => None
    }
  }

  def fromJson(in: String): Either[Error,Configuration] = decode[Configuration](in)
}
